package com.retailgstbilling.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:migration;MODE=PostgreSQL", "app.seed.enabled=true"})
class OpeningBatchMigrationTest {
    @Autowired OpeningBatchMigration migration;
    @Autowired JdbcTemplate jdbc;

    @Test
    void repeatedMigrationKeepsCurrentStockAndHistoricalSales() {
        migration.run(null);
        assertThat(count("select count(*) from stock_batch")).isEqualTo(12);
        assertThat(count("select count(*) from batch_allocation")).isEqualTo(8);
        assertThat(count("select sum(remaining_qty) from stock_batch")).isEqualTo(count("select sum(stock_qty) from product"));
        assertThat(count("select sum(quantity) from batch_allocation")).isEqualTo(count("select sum(quantity) from invoice_item"));
    }

    private int count(String sql) { return jdbc.queryForObject(sql, Integer.class); }
}
