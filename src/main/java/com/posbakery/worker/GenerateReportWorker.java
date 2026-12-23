package com.posbakery.worker;

import com.fasterxml.jackson.databind.JsonNode;
import com.posbakery.core.ApiResponse;
import com.posbakery.api.ApiClient;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class GenerateReportWorker extends SwingWorker<JsonNode, Void> {
    private final ApiClient apiClient;
    private final String fromDate;
    private final String toDate;
    private final Consumer<JsonNode> onSuccess;
    private final Consumer<String> onError;

    public GenerateReportWorker(
            ApiClient apiClient,
            String fromDate,
            String toDate,
            Consumer<JsonNode> onSuccess,
            Consumer<String> onError) {
        this.apiClient = apiClient;
        this.fromDate = fromDate;
        this.toDate = toDate;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected JsonNode doInBackground() throws Exception {
        String path = String.format("/dashboard/summary?from=%s&to=%s", fromDate, toDate);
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
}
