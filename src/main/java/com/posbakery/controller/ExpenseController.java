package com.posbakery.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.posbakery.api.ApiClient;
import com.posbakery.core.ApiResponse;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class ExpenseController {
    private final ApiClient apiClient;

    public ExpenseController(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void loadExpenses(Consumer<JsonNode> onSuccess, Consumer<String> onError) {
        new SwingWorker<JsonNode, Void>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                ApiResponse resp = apiClient.get("/expenses");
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

    public void createExpense(String category, String description, double amount, String expenseDate,
                              Consumer<String> onSuccess, Consumer<String> onError) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                ApiResponse resp = apiClient.post("/expenses", Map.of(
                        "expense_category", category,
                        "description", description,
                        "amount", amount,
                        "expense_date", expenseDate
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

    public void updateExpense(long id, String category, String description, double amount, String expenseDate,
                              Consumer<String> onSuccess, Consumer<String> onError) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                ApiResponse resp = apiClient.put("/expenses/" + id, Map.of(
                        "expense_category", category,
                        "description", description,
                        "amount", amount,
                        "expense_date", expenseDate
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

    public void deleteExpense(long id, Consumer<String> onSuccess, Consumer<String> onError) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                ApiResponse resp = apiClient.delete("/expenses/" + id);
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
