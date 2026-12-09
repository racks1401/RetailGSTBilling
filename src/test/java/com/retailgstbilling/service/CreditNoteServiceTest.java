package com.retailgstbilling.service;

import com.retailgstbilling.repository.*;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:returns;MODE=PostgreSQL", "app.seed.enabled=true"})
class CreditNoteServiceTest {
    @Autowired CreditNoteService service;
    @Autowired CreditNoteRepository notes;
    @Autowired InvoiceRepository invoices;
    @Autowired ProductRepository products;

    @Test
    void partialReturnsRestoreStockAndReconcileTheOriginalInvoice() {
        var original = invoices.findAll().stream().filter(i -> i.getInvoiceNumber().endsWith("000002")).findFirst().orElseThrow();
        var invoice = invoices.findDetailedById(original.getId()).orElseThrow();
        var cable = invoice.getItems().getFirst();
        var lamp = invoice.getItems().getLast();
        long productId = cable.getProduct().getId();
        int starting = products.findById(productId).orElseThrow().getStockQty();
        var first = service.issue(invoice.getId(), LocalDate.now(), Map.of(cable.getId(), 1), "staff");
        assertThatThrownBy(() -> service.issue(invoice.getId(), LocalDate.now(), Map.of(cable.getId(), 3), "staff"))
                .isInstanceOf(BillingException.class);
        assertThat(notes.count()).isOne();
        assertThat(products.findById(productId).orElseThrow().getStockQty()).isEqualTo(starting + 1);
        var last = service.issue(invoice.getId(), LocalDate.now(), Map.of(cable.getId(), 2, lamp.getId(), 1), "staff");
        assertThat(last.getNumber()).isEqualTo("CN-000002");
        assertThat(first.getTotal().add(last.getTotal())).isEqualByComparingTo(invoice.getGrandTotal());
        assertThat(first.getIgstAmount().add(last.getIgstAmount())).isEqualByComparingTo(invoice.getIgstTotal());
        assertThat(products.findById(productId).orElseThrow().getStockQty()).isEqualTo(starting + 3);
    }
}
