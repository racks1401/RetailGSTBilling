package com.retailgstbilling.service;

public class BillingException extends RuntimeException {
    public BillingException(String message) {
        super(message);
    }
}
