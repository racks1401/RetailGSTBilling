package com.retailgstbilling.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class StoreSettings {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String storeName;

    @Column(nullable = false, length = 15)
    private String gstin;

    @Column(nullable = false, length = 2)
    private String stateCode;

    @Column(nullable = false, length = 500)
    private String address;

    @Column(nullable = false, length = 30)
    private String invoicePrefix;

    @Column(nullable = false)
    private long nextInvoiceSeq;

    protected StoreSettings() {
    }

    public StoreSettings(String storeName, String gstin, String stateCode, String address,
                         String invoicePrefix, long nextInvoiceSeq) {
        this.storeName = storeName;
        this.gstin = gstin;
        this.stateCode = stateCode;
        this.address = address;
        this.invoicePrefix = invoicePrefix;
        this.nextInvoiceSeq = nextInvoiceSeq;
    }

    public Long getId() {
        return id;
    }

    public String getStoreName() {
        return storeName;
    }

    public String getGstin() {
        return gstin;
    }

    public String getStateCode() {
        return stateCode;
    }

    public String getAddress() {
        return address;
    }

    public String getInvoicePrefix() {
        return invoicePrefix;
    }

    public long getNextInvoiceSeq() {
        return nextInvoiceSeq;
    }

    public String takeInvoiceNumber() {
        long sequence = nextInvoiceSeq;
        nextInvoiceSeq = Math.incrementExact(sequence);
        return invoicePrefix + String.format(java.util.Locale.ROOT, "%06d", sequence);
    }
}
