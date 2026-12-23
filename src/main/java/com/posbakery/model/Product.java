package com.posbakery.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Product {
    private long id;
    @JsonProperty("category_id")
    private long categoryId;
    @JsonProperty("category_name")
    private String categoryName;
    private String sku;
    private String name;
    @JsonProperty("selling_price")
    private BigDecimal sellingPrice;
    @JsonProperty("cost_price")
    private BigDecimal costPrice;
    @JsonProperty("stock_on_hand")
    private int stockOnHand;
    @JsonProperty("available_stock")
    private int availableStock;
    @JsonProperty("minimum_stock")
    private int minimumStock;
    @JsonProperty("photo_path")
    private String photoPath;
    @JsonProperty("is_active")
    private boolean active = true;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getCategoryId() { return categoryId; }
    public void setCategoryId(long categoryId) { this.categoryId = categoryId; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public BigDecimal getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(BigDecimal sellingPrice) { this.sellingPrice = sellingPrice; }

    public BigDecimal getCostPrice() { return costPrice; }
    public void setCostPrice(BigDecimal costPrice) { this.costPrice = costPrice; }

    public int getStockOnHand() { return stockOnHand; }
    public void setStockOnHand(int stockOnHand) { this.stockOnHand = stockOnHand; }

    public int getAvailableStock() { return availableStock; }
    public void setAvailableStock(int availableStock) { this.availableStock = availableStock; }

    public int getMinimumStock() { return minimumStock; }
    public void setMinimumStock(int minimumStock) { this.minimumStock = minimumStock; }

    public String getPhotoPath() { return photoPath; }
    public void setPhotoPath(String photoPath) { this.photoPath = photoPath; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
