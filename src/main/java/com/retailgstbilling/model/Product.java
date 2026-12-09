package com.retailgstbilling.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 60)
    private String sku;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(nullable = false, length = 8)
    private String hsnCode;

    @Column(nullable = false, length = 20)
    private String unit;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal gstRate;

    @Column(nullable = false)
    private int stockQty;

    @Column(nullable = false)
    private int reorderLevel;

    @Column(nullable = false)
    private boolean active;

    protected Product() {
    }

    public Product(String sku, String name, String category, String hsnCode, String unit,
                   BigDecimal unitPrice, BigDecimal gstRate, int stockQty, int reorderLevel,
                   boolean active) {
        this.stockQty = stockQty;
        updateCatalog(sku, name, category, hsnCode, unit, unitPrice, gstRate, reorderLevel, active);
    }

    public void updateCatalog(String sku, String name, String category, String hsnCode, String unit,
                              BigDecimal unitPrice, BigDecimal gstRate, int reorderLevel, boolean active) {
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.hsnCode = hsnCode;
        this.unit = unit;
        this.unitPrice = unitPrice.setScale(2, RoundingMode.HALF_UP);
        this.gstRate = gstRate.setScale(2, RoundingMode.HALF_UP);
        this.reorderLevel = reorderLevel;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getHsnCode() {
        return hsnCode;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getGstRate() {
        return gstRate;
    }

    public int getStockQty() {
        return stockQty;
    }

    public void changeStock(int delta) {
        int updated = Math.addExact(stockQty, delta);
        if (updated < 0) {
            throw new IllegalArgumentException("Insufficient stock for " + sku);
        }
        stockQty = updated;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public boolean isActive() {
        return active;
    }
}
