package com.posbakery.worker;

import com.posbakery.core.ApiResponse;
import com.posbakery.model.Product;
import com.posbakery.api.ApiClient;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

public class SaveProductWorker extends SwingWorker<Product, Void> {
    private final ApiClient apiClient;
    private final Product product;
    private final Consumer<Product> onSuccess;
    private final Consumer<String> onError;

    public SaveProductWorker(
            ApiClient apiClient,
            Product product,
            Consumer<Product> onSuccess,
            Consumer<String> onError) {
        this.apiClient = apiClient;
        this.product = product;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected Product doInBackground() throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("category_id", product.getCategoryId());
        body.put("sku", product.getSku());
        body.put("name", product.getName());
        body.put("selling_price", product.getSellingPrice());
        body.put("cost_price", product.getCostPrice());
        body.put("stock_on_hand", product.getStockOnHand());
        body.put("minimum_stock", product.getMinimumStock());
        body.put("photo_path", product.getPhotoPath());
        body.put("is_active", product.isActive());

        ApiResponse resp = product.getId() > 0
                ? apiClient.put("/products/" + product.getId(), body)
                : apiClient.post("/products", body);
        if (!resp.isSuccess()) {
            throw new IllegalStateException(resp.getMessage());
        }
        return apiClient.mapper().treeToValue(resp.getData(), Product.class);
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
