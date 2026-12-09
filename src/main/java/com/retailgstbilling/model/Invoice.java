package com.retailgstbilling.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Invoice {
    public enum SupplyType { INTRA_STATE, INTER_STATE }
    public enum Status { FINALIZED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50, updatable = false)
    private String invoiceNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(nullable = false, updatable = false)
    private Customer customer;

    @Column(nullable = false, updatable = false)
    private LocalDate invoiceDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private SupplyType supplyType;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal cgstTotal;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal sgstTotal;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal igstTotal;

    @Column(nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal grandTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Status status;

    @Column(length = 500, updatable = false)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false, updatable = false)
    private AppUser createdBy;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.PERSIST)
    @OrderBy("id")
    private List<InvoiceItem> items = new ArrayList<>();

    @Column(precision = 12, scale = 2, columnDefinition = "decimal(12,2) default 0", nullable = false)
    private BigDecimal roundOff = new BigDecimal("0.00");

    public BigDecimal getRoundOff() { return roundOff; }

    public void applyRoundOff() {
        BigDecimal rounded = grandTotal.setScale(0, RoundingMode.HALF_UP).setScale(2);
        roundOff = rounded.subtract(grandTotal);
        grandTotal = rounded;
    }

    @Column(length = 15, updatable = false)
    private String customerGstinSnapshot;

    @Column(columnDefinition = "boolean default false", nullable = false)
    private boolean customerTaxSnapshotCaptured;

    protected Invoice() {
    }

    public Invoice(String invoiceNumber, Customer customer, LocalDate invoiceDate, SupplyType supplyType,
                   BigDecimal subtotal, BigDecimal cgstTotal, BigDecimal sgstTotal, BigDecimal igstTotal,
                   BigDecimal grandTotal, String notes, AppUser createdBy) {
        this.invoiceNumber = invoiceNumber;
        this.customer = customer;
        this.customerGstinSnapshot = customer.getGstin();
        this.customerTaxSnapshotCaptured = true;
        this.invoiceDate = invoiceDate;
        this.supplyType = supplyType;
        this.subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        this.cgstTotal = cgstTotal.setScale(2, RoundingMode.HALF_UP);
        this.sgstTotal = sgstTotal.setScale(2, RoundingMode.HALF_UP);
        this.igstTotal = igstTotal.setScale(2, RoundingMode.HALF_UP);
        this.grandTotal = grandTotal.setScale(2, RoundingMode.HALF_UP);
        this.status = Status.FINALIZED;
        this.notes = notes;
        this.createdBy = createdBy;
    }

    public void addItem(Product product, int quantity, BigDecimal taxableValue, BigDecimal cgstAmount,
                        BigDecimal sgstAmount, BigDecimal igstAmount, BigDecimal lineTotal) {
        if (id != null) {
            throw new IllegalStateException("Saved invoices cannot accept new items");
        }
        items.add(new InvoiceItem(this, product, quantity, taxableValue, cgstAmount, sgstAmount,
                igstAmount, lineTotal));
    }

    public List<InvoiceItem> getItems() {
        return List.copyOf(items);
    }

    public Long getId() {
        return id;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public Customer getCustomer() {
        return customer;
    }

    public LocalDate getInvoiceDate() {
        return invoiceDate;
    }

    public SupplyType getSupplyType() {
        return supplyType;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getCgstTotal() {
        return cgstTotal;
    }

    public BigDecimal getSgstTotal() {
        return sgstTotal;
    }

    public BigDecimal getIgstTotal() {
        return igstTotal;
    }

    public BigDecimal getGrandTotal() {
        return grandTotal;
    }

    public Status getStatus() {
        return status;
    }

    public String getNotes() {
        return notes;
    }

    public AppUser getCreatedBy() {
        return createdBy;
    }
}
