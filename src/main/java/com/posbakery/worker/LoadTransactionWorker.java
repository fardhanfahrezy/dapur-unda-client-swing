package com.posbakery.worker;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.posbakery.api.ApiClient;
import com.posbakery.core.ApiResponse;
import com.posbakery.core.PageResult;
import com.posbakery.core.SessionManager;
import com.posbakery.model.Transaction;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class LoadTransactionWorker extends SwingWorker<PageResult<Transaction>, Void> {
    private final ApiClient apiClient;
    private final String search;
    private final String fromDate;
    private final String toDate;
    private final int page;
    private final int limit;
    private final Consumer<PageResult<Transaction>> onSuccess;
    private final Consumer<String> onError;

    public LoadTransactionWorker(
            ApiClient apiClient,
            String search,
            String fromDate,
            String toDate,
            int page,
            int limit,
            Consumer<PageResult<Transaction>> onSuccess,
            Consumer<String> onError) {
        this.apiClient = apiClient;
        this.search = search;
        this.fromDate = fromDate;
        this.toDate = toDate;
        this.page = page;
        this.limit = limit;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected PageResult<Transaction> doInBackground() throws Exception {
        String base = SessionManager.isAdmin() ? "/sales" : "/sales/my";
        StringBuilder path = new StringBuilder(base).append("?page=").append(page).append("&limit=").append(limit);
        if (search != null && !search.isBlank()) {
            path.append("&search=").append(URLEncoder.encode(search.trim(), StandardCharsets.UTF_8));
        }
        if (fromDate != null && !fromDate.isBlank()) {
            path.append("&from=").append(URLEncoder.encode(fromDate.trim(), StandardCharsets.UTF_8));
        }
        if (toDate != null && !toDate.isBlank()) {
            path.append("&to=").append(URLEncoder.encode(toDate.trim(), StandardCharsets.UTF_8));
        }
        ApiResponse resp = apiClient.get(path.toString());
        if (!resp.isSuccess()) {
            throw new IllegalStateException(resp.getMessage());
        }
        JsonNode data = resp.getData();
        List<Transaction> items = apiClient.mapper().convertValue(data.path("items"), new TypeReference<List<Transaction>>() {});
        JsonNode pg = data.path("pagination");
        return new PageResult<>(
                items,
                pg.path("page").asInt(1),
                pg.path("limit").asInt(limit),
                pg.path("total").asInt(items.size()),
                pg.path("total_pages").asInt(1)
        );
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
