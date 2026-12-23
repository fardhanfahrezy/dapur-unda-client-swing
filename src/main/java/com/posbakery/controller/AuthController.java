package com.posbakery.controller;

import com.posbakery.api.ApiClient;
import com.posbakery.model.User;
import com.posbakery.worker.LoginWorker;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class AuthController {
    private final ApiClient apiClient;

    public AuthController(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void login(String username, String password, Consumer<User> onSuccess, Consumer<String> onError) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            onError.accept("Username dan password wajib diisi.");
            return;
        }
        new LoginWorker(apiClient, username.trim(), password, onSuccess, onError).execute();
    }

    public void logout(Runnable onDone) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                try {
                    apiClient.post("/auth/logout", Map.of());
                } catch (Exception ignored) {
                    // Sign out locally even when server is unreachable.
                }
                return null;
            }

            @Override
            protected void done() {
                if (onDone != null) {
                    onDone.run();
                }
            }
        }.execute();
    }
}
