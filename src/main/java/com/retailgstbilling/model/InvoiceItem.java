package com.retailgstbilling.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Entity
public class InvoiceItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private Product product;

    @Column(nullable = false, updatable = false)
    private String productNameSnapshot;

    @Column(nullable = false, length = 8, updatable = false)
    private String hsnSnapshot;

    @Column(nullable = false, updatable = false)
    private int quantity;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal taxableValue;

    @Column(nullable = false, precision = 5, scale = 2, updatable = false)
    private BigDecimal gstRate;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal cgstAmount;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal sgstAmount;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal igstAmount;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal lineTotal;

    protected InvoiceItem() {
    }

    InvoiceItem(Invoice invoice, Product product, int quantity, BigDecimal taxableValue,
                BigDecimal cgstAmount, BigDecimal sgstAmount, BigDecimal igstAmount, BigDecimal lineTotal) {
        this.invoice = invoice;
        this.product = product;
        this.productNameSnapshot = product.getName();
        this.hsnSnapshot = product.getHsnCode();
        this.quantity = quantity;
        this.unitPrice = product.getUnitPrice();
        this.gstRate = product.getGstRate();
        this.taxableValue = taxableValue.setScale(2, RoundingMode.HALF_UP);
        this.cgstAmount = cgstAmount.setScale(2, RoundingMode.HALF_UP);
        this.sgstAmount = sgstAmount.setScale(2, RoundingMode.HALF_UP);
        this.igstAmount = igstAmount.setScale(2, RoundingMode.HALF_UP);
        this.lineTotal = lineTotal.setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() {
        return id;
    }

    public Invoice getInvoice() {
        return invoice;
    }

    public Product getProduct() {
        return product;
    }

    public String getProductNameSnapshot() {
        return productNameSnapshot;
    }

    public String getHsnSnapshot() {
        return hsnSnapshot;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public BigDecimal getTaxableValue() {
        return taxableValue;
    }

    public BigDecimal getGstRate() {
        return gstRate;
    }

    public BigDecimal getCgstAmount() {
        return cgstAmount;
    }

    public BigDecimal getSgstAmount() {
        return sgstAmount;
    }

    public BigDecimal getIgstAmount() {
        return igstAmount;
    }

    public BigDecimal getLineTotal() {
        return lineTotal;
    }
}
