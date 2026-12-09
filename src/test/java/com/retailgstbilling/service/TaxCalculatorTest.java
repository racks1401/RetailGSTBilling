package com.retailgstbilling.service;

import com.retailgstbilling.model.Invoice.SupplyType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class TaxCalculatorTest {
    private final TaxCalculator calculator = new TaxCalculator();

    @ParameterizedTest
    @CsvSource({
            "10, 2, 120.50, 18, INTRA_STATE, 241.00, 21.69, 21.69, 0.00, 284.38",
            "10, 1, 0.10, 5, INTRA_STATE, 0.10, 0.01, 0.00, 0.00, 0.11",
            "07, 3, 100.25, 12, INTER_STATE, 300.75, 0.00, 0.00, 36.09, 336.84",
            "27, 1, 100.01, 28, INTER_STATE, 100.01, 0.00, 0.00, 28.00, 128.01",
            "10, 2, 10.005, 0, INTRA_STATE, 20.02, 0.00, 0.00, 0.00, 20.02"
    })
    void calculatesLineAmounts(String customerState, int quantity, BigDecimal price, BigDecimal slab,
                               SupplyType type, BigDecimal taxable, BigDecimal cgst, BigDecimal sgst,
                               BigDecimal igst, BigDecimal total) {
        assertThat(calculator.calculate("10", customerState, quantity, price, slab))
                .isEqualTo(new TaxCalculator.LineTax(type, taxable, cgst, sgst, igst, total));
    }

    @Test
    void discountsReduceTaxableValueBeforeTax() {
        var price = new BigDecimal("100.00");
        var rate = new BigDecimal("18");
        var percent = calculator.calculate("10", "27", 2, price, rate, BigDecimal.TEN, BigDecimal.ZERO);
        var flat = calculator.calculate("10", "27", 2, price, rate, BigDecimal.ZERO, new BigDecimal("20.00"));
        assertThat(percent).isEqualTo(flat);
        assertThat(flat.igstAmount()).isEqualByComparingTo("32.40");
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> calculator.calculate(
                "10", "27", 2, price, rate, new BigDecimal("101"), BigDecimal.ZERO))
                .isInstanceOf(BillingException.class);
    }

    @Test
    void rejectsInvalidInputs() {
        assertThatIllegalArgumentException().isThrownBy(
                () -> calculator.calculate("10", "27", 0, BigDecimal.ONE, BigDecimal.ZERO));
        assertThatIllegalArgumentException().isThrownBy(
                () -> calculator.calculate("10", "27", 1, BigDecimal.ONE.negate(), BigDecimal.ZERO));
        assertThatIllegalArgumentException().isThrownBy(
                () -> calculator.calculate("10", "27", 1, BigDecimal.ONE, BigDecimal.ONE));
        assertThatIllegalArgumentException().isThrownBy(
                () -> calculator.calculate("10", "7", 1, BigDecimal.ONE, BigDecimal.ZERO));
    }
}
