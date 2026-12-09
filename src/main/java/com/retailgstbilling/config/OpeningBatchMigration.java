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
        updateMovementConstraint();
        jdbc.update("""
                update invoice i set customer_gstin_snapshot = (select c.gstin from customer c where c.id = i.customer_id),
                customer_tax_snapshot_captured = true where customer_tax_snapshot_captured = false
                """);
        jdbc.update("""
                insert into stock_batch (product_id, batch_number, expiry_date, purchase_cost, remaining_qty, created_at)
                select p.id, 'OPENING', null, 0.00, p.stock_qty, current_timestamp from product p
                where not exists (select 1 from stock_batch b where b.product_id = p.id)
                """);
        // V1 stock already reflects these sales.
        jdbc.update("""
                insert into batch_allocation (invoice_item_id, batch_id, quantity)
                select i.id, b.id, i.quantity from invoice_item i
                join stock_batch b on b.product_id = i.product_id and b.batch_number = 'OPENING'
                where not exists (select 1 from batch_allocation a where a.invoice_item_id = i.id)
                """);
    }

    private void updateMovementConstraint() {
        var oldChecks = jdbc.queryForList("""
                select tc.constraint_name
                from information_schema.table_constraints tc
                join information_schema.check_constraints cc
                  on cc.constraint_schema = tc.constraint_schema and cc.constraint_name = tc.constraint_name
                where lower(tc.table_name) = 'stock_movement' and lower(tc.table_schema) = lower(current_schema)
                  and lower(cc.check_clause) like '%movement_type%'
                  and upper(cc.check_clause) like '%OPENING%' and upper(cc.check_clause) like '%ADJUSTMENT%'
                  and upper(cc.check_clause) not like '%RETURN%'
                """, String.class);
        for (String name : oldChecks) {
            jdbc.execute("alter table stock_movement drop constraint \"" + name.replace("\"", "\"\"") + "\"");
        }
        if (!oldChecks.isEmpty()) {
            jdbc.execute("""
                    alter table stock_movement add constraint stock_movement_allowed_types
                    check (movement_type in ('OPENING','SALE','RESTOCK','ADJUSTMENT','RETURN'))
                    """);
        }
    }
}
