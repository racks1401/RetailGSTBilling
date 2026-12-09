package com.retailgstbilling.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
public class OpeningBatchMigration implements ApplicationRunner {
    private final JdbcTemplate jdbc;

    public OpeningBatchMigration(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        jdbc.update("""
                insert into stock_batch (product_id, batch_number, expiry_date, purchase_cost, remaining_qty, created_at)
                select p.id, 'OPENING', null, 0.00, p.stock_qty, current_timestamp from product p
                where not exists (select 1 from stock_batch b where b.product_id = p.id)
                """);
        jdbc.update("""
                update stock_batch b set remaining_qty = (select p.stock_qty from product p where p.id = b.product_id)
                where b.batch_number = 'OPENING' and not exists
                    (select 1 from stock_batch other where other.product_id = b.product_id and other.id <> b.id)
                """);
        // V1 stock already reflects these sales.
        jdbc.update("""
                insert into batch_allocation (invoice_item_id, batch_id, quantity)
                select i.id, b.id, i.quantity from invoice_item i
                join stock_batch b on b.product_id = i.product_id and b.batch_number = 'OPENING'
                where not exists (select 1 from batch_allocation a where a.invoice_item_id = i.id)
                """);
    }
}
