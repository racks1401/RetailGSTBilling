package com.retailgstbilling.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
public class CreditNote {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Column(name = "credit_number", nullable = false, unique = true, length = 60)
    private String number;

    @Column(nullable = false)
    private LocalDate creditDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private AppUser createdBy;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal taxableValue;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal cgstAmount;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal sgstAmount;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal igstAmount;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal roundOff;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    protected CreditNote() {}

    public CreditNote(Invoice invoice, String number, LocalDate creditDate, AppUser createdBy,
            BigDecimal taxableValue, BigDecimal cgstAmount, BigDecimal sgstAmount,
            BigDecimal igstAmount, BigDecimal roundOff, BigDecimal total) {
        this.invoice = invoice;
        this.number = number;
        this.creditDate = creditDate;
        this.createdBy = createdBy;
        this.taxableValue = taxableValue;
        this.cgstAmount = cgstAmount;
        this.sgstAmount = sgstAmount;
        this.igstAmount = igstAmount;
        this.roundOff = roundOff;
        this.total = total;
    }

    public Long getId() { return id; }
    public Invoice getInvoice() { return invoice; }
    public String getNumber() { return number; }
    public LocalDate getCreditDate() { return creditDate; }
    public AppUser getCreatedBy() { return createdBy; }
    public BigDecimal getTaxableValue() { return taxableValue; }
    public BigDecimal getCgstAmount() { return cgstAmount; }
    public BigDecimal getSgstAmount() { return sgstAmount; }
    public BigDecimal getIgstAmount() { return igstAmount; }
    public BigDecimal getRoundOff() { return roundOff; }
    public BigDecimal getTotal() { return total; }
}
