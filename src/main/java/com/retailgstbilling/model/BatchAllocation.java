package com.retailgstbilling.model;

import jakarta.persistence.*;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"invoice_item_id", "batch_id"}))
public class BatchAllocation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_item_id", nullable = false)
    private InvoiceItem invoiceItem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batch_id", nullable = false)
    private StockBatch batch;

    @Column(nullable = false)
    private int quantity;

    protected BatchAllocation() {}

    public BatchAllocation(InvoiceItem invoiceItem, StockBatch batch, int quantity) {
        this.invoiceItem = invoiceItem;
        this.batch = batch;
        this.quantity = quantity;
    }

    public Long getId() { return id; }
    public InvoiceItem getInvoiceItem() { return invoiceItem; }
    public StockBatch getBatch() { return batch; }
    public int getQuantity() { return quantity; }
}
