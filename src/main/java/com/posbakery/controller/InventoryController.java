package com.posbakery.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.posbakery.api.ApiClient;
import com.posbakery.core.ApiResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class InventoryController {
    private final ApiClient apiClient;

    public InventoryController(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void loadOverview(String search, int page, int limit, Consumer<JsonNode> onSuccess, Consumer<String> onError) {
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                String path = "/inventory?page=" + page + "&limit=" + limit;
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

    public void loadMovements(int limit, Consumer<JsonNode> onSuccess, Consumer<String> onError) {
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                ApiResponse resp = apiClient.get("/inventory/movements?limit=" + limit);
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

    public void adjustStock(long productId, String movementType, int delta, String notes,
                            Consumer<String> onSuccess, Consumer<String> onError) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                ApiResponse resp = apiClient.post("/inventory/adjustments", Map.of(
                        "product_id", productId,
                        "movement_type", movementType,
                        "quantity_delta", delta,
                        "notes", notes == null ? "" : notes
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
}
