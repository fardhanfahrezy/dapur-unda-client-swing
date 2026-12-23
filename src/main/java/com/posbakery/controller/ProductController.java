package com.posbakery.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.posbakery.api.ApiClient;
import com.posbakery.core.ApiResponse;
import com.posbakery.core.PageResult;
import com.posbakery.model.Category;
import com.posbakery.model.Product;
import com.posbakery.worker.LoadProductWorker;
import com.posbakery.worker.SaveProductWorker;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class ProductController {
    private final ApiClient apiClient;

    public ProductController(ApiClient apiClient) {
        this.apiClient = apiClient;
    }

    public void loadProducts(
            String search,
            Long categoryId,
            int page,
            int limit,
            Consumer<PageResult<Product>> onSuccess,
            Consumer<String> onError) {
        loadProducts(search, categoryId, false, page, limit, onSuccess, onError);
    }

    public void loadProducts(
            String search,
            Long categoryId,
            boolean onlyActive,
            int page,
            int limit,
            Consumer<PageResult<Product>> onSuccess,
            Consumer<String> onError) {
        new LoadProductWorker(apiClient, search, categoryId, onlyActive, page, limit, onSuccess, onError).execute();
    }

    public void saveProduct(Product product, Consumer<Product> onSuccess, Consumer<String> onError) {
        new SaveProductWorker(apiClient, product, onSuccess, onError).execute();
    }

    public void deactivateProduct(long id, Consumer<String> onSuccess, Consumer<String> onError) {
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                ApiResponse resp = apiClient.delete("/products/" + id);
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

    public void loadCategories(Consumer<List<Category>> onSuccess, Consumer<String> onError) {
        new SwingWorker<List<Category>, Void>() {
            @Override
            protected List<Category> doInBackground() throws Exception {
                ApiResponse resp = apiClient.get("/categories");
                if (!resp.isSuccess()) {
                    throw new IllegalStateException(resp.getMessage());
                }
                return apiClient.mapper().convertValue(resp.getData(), new TypeReference<List<Category>>() {});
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

    public void createCategory(String name, String description, Consumer<Category> onSuccess, Consumer<String> onError) {
        new SwingWorker<Category, Void>() {
            @Override
            protected Category doInBackground() throws Exception {
                Map<String, Object> body = description != null && !description.isBlank()
                        ? Map.of("name", name, "description", description)
                        : Map.of("name", name);
                ApiResponse resp = apiClient.post("/categories", body);
                if (!resp.isSuccess()) {
                    throw new IllegalStateException(resp.getMessage());
                }
                return apiClient.mapper().treeToValue(resp.getData(), Category.class);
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
