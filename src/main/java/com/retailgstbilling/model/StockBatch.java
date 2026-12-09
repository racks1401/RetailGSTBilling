package com.retailgstbilling.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "batch_number"}))
public class StockBatch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "batch_number", nullable = false, length = 60)
    private String batchNumber;

    private LocalDate expiryDate;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal purchaseCost;

    @Column(nullable = false)
    private int remainingQty;

    @Column(nullable = false)
    private Instant createdAt;

    protected StockBatch() {}

    public StockBatch(Product product, String batchNumber, LocalDate expiryDate, BigDecimal purchaseCost,
            int remainingQty, Instant createdAt) {
        this.product = product;
        this.batchNumber = batchNumber;
        this.expiryDate = expiryDate;
        this.purchaseCost = purchaseCost;
        this.remainingQty = remainingQty;
        this.createdAt = createdAt;
    }

    public void changeQuantity(int delta) {
        int next = Math.addExact(remainingQty, delta);
        if (next < 0) throw new IllegalArgumentException("Insufficient batch stock");
        remainingQty = next;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public String getBatchNumber() { return batchNumber; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public BigDecimal getPurchaseCost() { return purchaseCost; }
    public int getRemainingQty() { return remainingQty; }
    public Instant getCreatedAt() { return createdAt; }
}
