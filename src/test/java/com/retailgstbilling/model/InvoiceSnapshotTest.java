package com.retailgstbilling.model;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class InvoiceSnapshotTest {
    @Autowired
    private TestEntityManager entities;

    @Test
    void catalogChangesDoNotChangeSavedInvoiceItems() {
        var price = new BigDecimal("120.50");
        var rate = new BigDecimal("18.00");
        var product = entities.persist(new Product("CAB-01", "Charging cable", "Electronics",
                "854442", "PCS", price, rate, 10, 3, true));
        var customer = entities.persist(new Customer("Meera", null, null, null, "10", "Patna"));
        var user = entities.persist(new AppUser("staff", "test-hash", "Staff", AppUser.Role.STAFF, true));
        var invoice = new Invoice("INV-001", customer, LocalDate.of(2026, 12, 1),
                Invoice.SupplyType.INTRA_STATE, price, new BigDecimal("10.85"), new BigDecimal("10.85"),
                BigDecimal.ZERO, new BigDecimal("142.20"), null, user);
        invoice.addItem(product, 1, price, new BigDecimal("10.85"), new BigDecimal("10.85"),
                BigDecimal.ZERO, new BigDecimal("142.20"));
        entities.persistAndFlush(invoice);

        product.updateCatalog("CAB-01", "USB cable", "Electronics", "854449", "PCS",
                new BigDecimal("250.00"), new BigDecimal("12.00"), 3, true);
        entities.flush();
        entities.clear();

        var reloaded = entities.find(Invoice.class, invoice.getId());
        assertThat(reloaded.getItems()).singleElement().satisfies(item -> {
            assertThat(item.getProduct().getName()).isEqualTo("USB cable");
            assertThat(item.getProductNameSnapshot()).isEqualTo("Charging cable");
            assertThat(item.getHsnSnapshot()).isEqualTo("854442");
            assertThat(item.getUnitPrice()).isEqualTo(price);
            assertThat(item.getGstRate()).isEqualTo(rate);
        });
        assertThatThrownBy(() -> reloaded.addItem(product, 1, price, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, price)).isInstanceOf(IllegalStateException.class);
    }
}
