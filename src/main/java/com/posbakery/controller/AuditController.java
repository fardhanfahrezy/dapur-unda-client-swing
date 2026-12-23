package com.posbakery.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.posbakery.api.ApiClient;
import com.posbakery.core.ApiResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class AuditController {
    private final ApiClient apiClient;

    public AuditController(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void loadAuditLogs(int limit, int offset, String search, Consumer<JsonNode> onSuccess, Consumer<String> onError) {
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                String path = "/audit-logs?limit=" + limit + "&offset=" + offset;
                if (search != null && !search.isBlank()) {
                    path += "&search=" + URLEncoder.encode(search.trim(), StandardCharsets.UTF_8);
                }
                ApiResponse resp = apiClient.get(path);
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
}
