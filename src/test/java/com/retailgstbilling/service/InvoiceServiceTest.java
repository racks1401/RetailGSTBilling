package com.retailgstbilling.service;

import com.retailgstbilling.model.AppUser;
import com.retailgstbilling.model.Customer;
import com.retailgstbilling.model.Product;
import com.retailgstbilling.model.StoreSettings;
import com.retailgstbilling.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:invoice-service;MODE=PostgreSQL")
class InvoiceServiceTest {
    @Autowired InvoiceService service;
    @Autowired InventoryService inventory;
    @Autowired CustomerRepository customers;
    @Autowired AppUserRepository users;
    @Autowired ProductRepository products;
    @Autowired StoreSettingsRepository stores;
    @Autowired InvoiceRepository invoices;
    @Autowired StockMovementRepository movements;
    @Autowired StockBatchRepository batches;

    @Test
    void repeatedProductLinesCannotOversellAndFailedInvoicesDoNotUseANumber() {
        var store = stores.save(new StoreSettings("Retail", "10AAAAA0000A1Z1", "10", "Patna", "R-", 1));
        users.save(new AppUser("operator", "test", "Operator", AppUser.Role.STAFF, true));
        var customer = customers.save(new Customer("Buyer", null, null, null, "27", "Mumbai"));
        var product = inventory.saveProduct(null, new Product("C1", "Cable", "Parts", "8544", "pcs",
                new BigDecimal("10.00"), new BigDecimal("18"), 3, 1, true));
        var two = new InvoiceService.LineRequest(product.getId(), 2);
        var date = LocalDate.of(2026, 1, 10);
        assertThatThrownBy(() -> service.createInvoice(customer.getId(), date, List.of(two, two), null, "operator"))
                .isInstanceOf(BillingException.class);
        assertThat(products.findById(product.getId()).orElseThrow().getStockQty()).isEqualTo(3);
        assertThat(stores.findById(store.getId()).orElseThrow().getNextInvoiceSeq()).isEqualTo(1);
        assertThat(invoices.count()).isZero();
        assertThat(movements.count()).isOne();

        var invoice = service.createInvoice(customer.getId(), date, List.of(two), null, "operator");
        assertThat(invoice.getInvoiceNumber()).isEqualTo("R-000001");
        assertThat(invoice.getGrandTotal()).isEqualByComparingTo("24.00");
        assertThat(invoice.getRoundOff()).isEqualByComparingTo("0.40");
        assertThat(products.findById(product.getId()).orElseThrow().getStockQty()).isOne();
        assertThat(movements.count()).isEqualTo(2);

        inventory.receiveBatch(product.getId(), 2, "Expired", LocalDate.now().minusDays(1), BigDecimal.ZERO, null);
        inventory.receiveBatch(product.getId(), 2, "Later", LocalDate.now().plusDays(10), BigDecimal.ZERO, null);
        inventory.receiveBatch(product.getId(), 2, "Soon", LocalDate.now().plusDays(2), BigDecimal.ZERO, null);
        service.createInvoice(customer.getId(), date, List.of(new InvoiceService.LineRequest(product.getId(), 3)),
                null, "operator");
        assertThat(batches.findByProductIdOrderByCreatedAtAscIdAsc(product.getId()))
                .extracting(batch -> batch.getRemainingQty()).containsExactly(1, 2, 1, 0);
        assertThatThrownBy(() -> service.createInvoice(customer.getId(), date,
                List.of(new InvoiceService.LineRequest(product.getId(), 3)), null, "operator"))
                .isInstanceOf(BillingException.class).hasMessageContaining("unexpired");
    }
}
