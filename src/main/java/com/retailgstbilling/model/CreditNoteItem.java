package com.retailgstbilling.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"credit_note_id", "invoice_item_id"}))
public class CreditNoteItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "credit_note_id", nullable = false)
    private CreditNote creditNote;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_item_id", nullable = false)
    private InvoiceItem invoiceItem;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal taxableValue;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal cgstAmount;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal sgstAmount;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal igstAmount;

    protected CreditNoteItem() {}

    public CreditNoteItem(CreditNote creditNote, InvoiceItem invoiceItem, int quantity, BigDecimal taxableValue,
            BigDecimal cgstAmount, BigDecimal sgstAmount, BigDecimal igstAmount) {
        this.creditNote = creditNote;
        this.invoiceItem = invoiceItem;
        this.quantity = quantity;
        this.taxableValue = taxableValue;
        this.cgstAmount = cgstAmount;
        this.sgstAmount = sgstAmount;
        this.igstAmount = igstAmount;
    }

    public Long getId() { return id; }
    public CreditNote getCreditNote() { return creditNote; }
    public InvoiceItem getInvoiceItem() { return invoiceItem; }
    public int getQuantity() { return quantity; }
    public BigDecimal getTaxableValue() { return taxableValue; }
    public BigDecimal getCgstAmount() { return cgstAmount; }
    public BigDecimal getSgstAmount() { return sgstAmount; }
    public BigDecimal getIgstAmount() { return igstAmount; }
}
