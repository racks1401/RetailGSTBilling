package com.retailgstbilling.controller;

import com.retailgstbilling.service.*;
import com.retailgstbilling.model.*;
import com.retailgstbilling.repository.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=${TEST_BILLING_URL:jdbc:h2:mem:reconciliation;MODE=PostgreSQL}",
        "spring.datasource.username=${TEST_BILLING_USER:sa}",
        "spring.datasource.password=${TEST_BILLING_PASSWORD:}"
})
class BillingReconciliationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired InventoryService inventory;
    @Autowired InvoiceService sales;
    @Autowired CreditNoteService returns;
    @Autowired GstReportController reports;
    @Autowired StoreSettingsRepository stores;
    @Autowired CustomerRepository customers;
    @Autowired AppUserRepository users;
    @Autowired InvoiceRepository invoices;
    @Autowired StockBatchRepository batches;

    @Test
    void freshSalesReturnsAndExportsBalance() {
        LocalDate date = LocalDate.now();
        stores.save(new StoreSettings("Audit Store", "10ABCDE1234A1Z1", "10", "Patna", "A-", 1));
        users.save(new AppUser("audit", "test", "Audit", AppUser.Role.STAFF, true));
        var buyer = customers.save(new Customer("Business", null, null, "27ABCDE1234A1Z1", "27", "Pune"));
        var consumer = customers.save(new Customer("Consumer", null, null, null, "10", "Patna"));
        var product = inventory.saveProduct(null, new Product("AUDIT-1", "Cable", "Parts", "8544", "pcs",
                new BigDecimal("9.95"), new BigDecimal("18"), 0, 0, true));
        long productId = product.getId();
        inventory.receiveBatch(productId, 9, "expired", date.minusDays(1), BigDecimal.ONE, null);
        inventory.receiveBatch(productId, 4, "later", date.plusDays(9), BigDecimal.ONE, null);
        inventory.receiveBatch(productId, 2, "early", date.plusDays(2), BigDecimal.ONE, null);

        var sale = sales.createInvoice(buyer.getId(), date, List.of(new InvoiceService.LineRequest(
                productId, 4, BigDecimal.ZERO, new BigDecimal("1.17"))), null, "audit");
        var item = invoices.findDetailedById(sale.getId()).orElseThrow().getItems().getFirst();
        assertThat(item.getTaxableValue().add(item.getIgstAmount()).add(sale.getRoundOff()))
                .isEqualByComparingTo(sale.getGrandTotal());
        assertThat(batchQuantity("early")).isZero();
        assertThat(batchQuantity("later")).isEqualTo(2);
        assertThat(batchQuantity("expired")).isEqualTo(9);

        returns.issue(sale.getId(), date, Map.of(item.getId(), 1), "audit");
        returns.issue(sale.getId(), date, Map.of(item.getId(), 2), "audit");
        assertThatThrownBy(() -> returns.issue(sale.getId(), date, Map.of(item.getId(), 2), "audit"))
                .isInstanceOf(BillingException.class);
        assertThat(batchQuantity("early")).isEqualTo(2);
        assertThat(batchQuantity("later")).isEqualTo(3);
        assertThat(jdbc.queryForObject("select count(*) from credit_note", Integer.class)).isEqualTo(2);

        sales.createInvoice(consumer.getId(), date, List.of(new InvoiceService.LineRequest(productId, 1)), null, "audit");
        var month = YearMonth.from(date);
        var json = reports.json(month).getBody();
        assertThat(json.b2b()).hasSize(1);
        assertThat(json.b2c()).hasSize(1);
        assertThat(json.hsn()).hasSize(1);
        var csv = reports.csv(month).getBody().lines().filter(line -> line.startsWith("HSN,")).findFirst().orElseThrow()
                .split(",");
        var netSql = """
                select (select sum(subtotal) from invoice) - (select sum(taxable_value) from credit_note),
                       (select sum(cgst_total) from invoice) - (select sum(cgst_amount) from credit_note),
                       (select sum(sgst_total) from invoice) - (select sum(sgst_amount) from credit_note),
                       (select sum(igst_total) from invoice) - (select sum(igst_amount) from credit_note)
                """;
        var amounts = jdbc.queryForObject(netSql, (rs, row) -> List.of(rs.getBigDecimal(1),
                rs.getBigDecimal(2), rs.getBigDecimal(3), rs.getBigDecimal(4)));
        var hsn = json.hsn().getFirst();
        var exported = List.of(hsn.taxable(), hsn.cgst(), hsn.sgst(), hsn.igst());
        for (int i = 0; i < amounts.size(); i++) {
            assertThat(exported.get(i)).isEqualByComparingTo(amounts.get(i));
            assertThat(new BigDecimal(csv[i + 3])).isEqualByComparingTo(amounts.get(i));
        }
    }

    private int batchQuantity(String name) {
        return batches.findAll().stream().filter(batch -> batch.getBatchNumber().equals(name))
                .findFirst().orElseThrow().getRemainingQty();
    }
}
