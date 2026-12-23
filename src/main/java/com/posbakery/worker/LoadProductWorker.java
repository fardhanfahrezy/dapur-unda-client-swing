package com.posbakery.worker;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.posbakery.api.ApiClient;
import com.posbakery.core.ApiResponse;
import com.posbakery.core.PageResult;
import com.posbakery.model.Product;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class LoadProductWorker extends SwingWorker<PageResult<Product>, Void> {
    private final ApiClient apiClient;
    private final String search;
    private final Long categoryId;
    private final boolean onlyActive;
    private final int page;
    private final int limit;
    private final Consumer<PageResult<Product>> onSuccess;
    private final Consumer<String> onError;

    public LoadProductWorker(
            ApiClient apiClient,
            String search,
            Long categoryId,
            boolean onlyActive,
            int page,
            int limit,
            Consumer<PageResult<Product>> onSuccess,
            Consumer<String> onError) {
        this.apiClient = apiClient;
        this.search = search;
        this.categoryId = categoryId;
        this.onlyActive = onlyActive;
        this.page = page;
        this.limit = limit;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected PageResult<Product> doInBackground() throws Exception {
        StringBuilder path = new StringBuilder("/products?page=").append(page).append("&limit=").append(limit);
        if (onlyActive) {
            path.append("&active=1");
        }
        if (search != null && !search.isBlank()) {
            path.append("&search=").append(URLEncoder.encode(search.trim(), StandardCharsets.UTF_8));
        }
        if (categoryId != null && categoryId > 0) {
            path.append("&category_id=").append(categoryId);
        }
        ApiResponse resp = apiClient.get(path.toString());
        if (!resp.isSuccess()) {
            throw new IllegalStateException(resp.getMessage());
        }
        JsonNode data = resp.getData();
        List<Product> items = apiClient.mapper().convertValue(data.path("items"), new TypeReference<List<Product>>() {});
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
