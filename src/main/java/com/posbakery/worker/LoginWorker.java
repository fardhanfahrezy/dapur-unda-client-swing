package com.posbakery.worker;

import com.posbakery.core.ApiResponse;
import com.posbakery.core.SessionManager;
import com.posbakery.model.User;
import com.posbakery.api.ApiClient;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class LoginWorker extends SwingWorker<ApiResponse, Void> {
    private final ApiClient apiClient;
    private final String username;
    private final String password;
    private final Consumer<User> onSuccess;
    private final Consumer<String> onError;

    public LoginWorker(
            ApiClient apiClient,
            String username,
            String password,
            Consumer<User> onSuccess,
            Consumer<String> onError) {
        this.apiClient = apiClient;
        this.username = username;
        this.password = password;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected ApiResponse doInBackground() throws Exception {
        return apiClient.post("/auth/login", Map.of("username", username, "password", password));
    }

    @Override
    protected void done() {
        try {
            ApiResponse resp = get();
            if (!resp.isSuccess()) {
                onError.accept(resp.getMessage());
                return;
            }
            String token = resp.getData().path("token").asText();
            User user = apiClient.mapper().treeToValue(resp.getData().path("user"), User.class);
            SessionManager.setSession(token, user);
            onSuccess.accept(user);
        } catch (Exception e) {
            onError.accept("Gagal terhubung ke server: " + e.getMessage());
        }
    }
}
