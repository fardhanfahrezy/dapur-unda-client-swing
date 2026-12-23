package com.posbakery.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.posbakery.api.ApiClient;
import com.posbakery.core.ApiResponse;
import com.posbakery.worker.GenerateReportWorker;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class ReportController {
    private final ApiClient apiClient;

    public ReportController(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void loadSummary(String fromDate, String toDate, Consumer<JsonNode> onSuccess, Consumer<String> onError) {
        new GenerateReportWorker(apiClient, fromDate, toDate, onSuccess, onError).execute();
    }

    public void loadProductReport(String fromDate, String toDate, Consumer<JsonNode> onSuccess, Consumer<String> onError) {
        fetchJson(String.format("/reports/products?from=%s&to=%s", fromDate, toDate), onSuccess, onError);
    }

    public void loadExpenseReport(String fromDate, String toDate, Consumer<JsonNode> onSuccess, Consumer<String> onError) {
        fetchJson(String.format("/reports/expenses?from=%s&to=%s", fromDate, toDate), onSuccess, onError);
    }

    public void exportExcel(String fromDate, String toDate, Consumer<byte[]> onSuccess, Consumer<String> onError) {
        String path = String.format("/reports/export.xlsx?from=%s&to=%s", fromDate, toDate);
        new SwingWorker<byte[], Void>() {
            @Override
            protected byte[] doInBackground() throws Exception {
                return apiClient.getBytes(path);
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

    private void fetchJson(String path, Consumer<JsonNode> onSuccess, Consumer<String> onError) {
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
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
