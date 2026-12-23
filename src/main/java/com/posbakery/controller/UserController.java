package com.posbakery.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.posbakery.api.ApiClient;
import com.posbakery.core.ApiResponse;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class UserController {
    private final ApiClient apiClient;

    public UserController(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void loadUsers(Consumer<JsonNode> onSuccess, Consumer<String> onError) {
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                ApiResponse resp = apiClient.get("/users");
                if (!resp.isSuccess()) {
                    throw new IllegalStateException(resp.getMessage());
                }
                return resp.getData();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (Exception e) {
                    onError.accept(e.getMessage());
                }
            }
        }.execute();
    }

    public void createUser(int roleId, String name, String username, String password,
                           Consumer<String> onSuccess, Consumer<String> onError) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                ApiResponse resp = apiClient.post("/users", Map.of(
                        "role_id", roleId,
                        "name", name,
                        "username", username,
                        "password", password
                ));
                if (!resp.isSuccess()) {
                    throw new IllegalStateException(resp.getMessage());
                }
                return resp.getMessage();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (Exception e) {
                    onError.accept(e.getMessage());
                }
            }
        }.execute();
    }

    public void updateUser(long id, int roleId, String name, Consumer<String> onSuccess, Consumer<String> onError) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                ApiResponse resp = apiClient.put("/users/" + id, Map.of(
                        "role_id", roleId,
                        "name", name
                ));
                if (!resp.isSuccess()) {
                    throw new IllegalStateException(resp.getMessage());
                }
                return resp.getMessage();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (Exception e) {
                    onError.accept(e.getMessage());
                }
            }
        }.execute();
    }

    public void setUserStatus(long id, boolean isActive, Consumer<String> onSuccess, Consumer<String> onError) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                ApiResponse resp = apiClient.patch("/users/" + id + "/status", Map.of("is_active", isActive));
                if (!resp.isSuccess()) {
                    throw new IllegalStateException(resp.getMessage());
                }
                return resp.getMessage();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (Exception e) {
                    onError.accept(e.getMessage());
                }
            }
        }.execute();
    }
}
