package com.retailgstbilling.service;

import com.retailgstbilling.model.Invoice.SupplyType;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class TaxCalculator {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final BigDecimal TWO = BigDecimal.valueOf(2);
    private static final List<BigDecimal> GST_SLABS = List.of(
            ZERO, new BigDecimal("5"), new BigDecimal("12"), new BigDecimal("18"), new BigDecimal("28"));

    public record LineTax(SupplyType supplyType, BigDecimal taxableValue, BigDecimal cgstAmount,
                          BigDecimal sgstAmount, BigDecimal igstAmount, BigDecimal lineTotal) {
    }

    public LineTax calculate(String storeState, String customerState, int quantity, BigDecimal unitPrice,
                             BigDecimal gstRate) {
        return calculate(storeState, customerState, quantity, unitPrice, gstRate, ZERO, ZERO);
    }

    public LineTax calculate(String storeState, String customerState, int quantity, BigDecimal unitPrice,
                             BigDecimal gstRate, BigDecimal percentage, BigDecimal flatDiscount) {
        var supplyType = supplyType(storeState, customerState);
        if (quantity < 1 || unitPrice == null || unitPrice.signum() < 0 || !isSupportedRate(gstRate)) {
            throw new IllegalArgumentException("Enter a positive quantity, a non-negative price and a valid GST slab");
        }

        var taxable = unitPrice.setScale(2, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(quantity));
        if (percentage.signum() < 0 || percentage.compareTo(BigDecimal.valueOf(100)) > 0
                || flatDiscount.signum() < 0 || flatDiscount.compareTo(taxable) > 0
                || (percentage.signum() != 0 && flatDiscount.signum() != 0)) {
            throw new BillingException("Choose a valid percentage or flat line discount");
        }
        var discount = taxable.multiply(percentage).movePointLeft(2).add(flatDiscount)
                .setScale(2, RoundingMode.HALF_UP);
        taxable = taxable.subtract(discount);
        var gst = taxable.multiply(gstRate).movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
        var lineTotal = taxable.add(gst);

        if (supplyType == SupplyType.INTER_STATE) {
            return new LineTax(supplyType, taxable, ZERO, ZERO, gst, lineTotal);
        }

        var cgst = gst.divide(TWO, 2, RoundingMode.HALF_UP);
        // Use the remainder for SGST so rounding preserves total GST.
        return new LineTax(supplyType, taxable, cgst, gst.subtract(cgst), ZERO, lineTotal);
    }

    public SupplyType supplyType(String storeState, String customerState) {
        if (storeState == null || customerState == null
                || !storeState.matches("[0-9]{2}") || !customerState.matches("[0-9]{2}")) {
            throw new IllegalArgumentException("Both state codes must have two digits");
        }
        return storeState.equals(customerState) ? SupplyType.INTRA_STATE : SupplyType.INTER_STATE;
    }

    public boolean isSupportedRate(BigDecimal gstRate) {
        return gstRate != null && GST_SLABS.stream().anyMatch(slab -> slab.compareTo(gstRate) == 0);
    }
}
