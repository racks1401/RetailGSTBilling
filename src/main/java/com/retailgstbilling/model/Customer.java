package com.retailgstbilling.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Customer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 30)
    private String phone;

    private String email;

    @Column(length = 15)
    private String gstin;

    @Column(nullable = false, length = 2)
    private String stateCode;

    @Column(nullable = false, length = 500)
    private String billingAddress;

    protected Customer() {
    }

    public Customer(String name, String phone, String email, String gstin, String stateCode,
                    String billingAddress) {
        update(name, phone, email, gstin, stateCode, billingAddress);
    }

    public void update(String name, String phone, String email, String gstin, String stateCode,
                       String billingAddress) {
        this.name = name;
        this.phone = phone;
        this.email = email;
        this.gstin = gstin;
        this.stateCode = stateCode;
        this.billingAddress = billingAddress;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    public String getGstin() {
        return gstin;
    }

    public String getStateCode() {
        return stateCode;
    }

    public String getBillingAddress() {
        return billingAddress;
    }
}
