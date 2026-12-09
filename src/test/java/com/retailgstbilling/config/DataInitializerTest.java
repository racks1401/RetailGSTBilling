package com.retailgstbilling.config;

import com.retailgstbilling.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:seed;MODE=PostgreSQL", "app.seed.enabled=true"})
class DataInitializerTest {
    @Autowired DataInitializer seed;
    @Autowired InvoiceRepository invoices;
    @Autowired ProductRepository products;
    @Autowired CustomerRepository customers;
    @Autowired StockMovementRepository movements;

    @Test
    void reloadingLeavesCatalogInvoicesAndLedgerIntact() {
        seed.run(null);
        assertThat(products.count()).isEqualTo(12);
        assertThat(customers.count()).isEqualTo(5);
        assertThat(invoices.count()).isEqualTo(4);
        assertThat(movements.count()).isEqualTo(20);
        assertThat(products.findBySku("NB-A5").orElseThrow().getStockQty()).isEqualTo(57);
    }
}
