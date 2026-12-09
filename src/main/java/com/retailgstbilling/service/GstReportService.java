package com.retailgstbilling.service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class GstReportService {
    public record Row(String section, String key, long quantity, BigDecimal taxable, BigDecimal cgst,
                      BigDecimal sgst, BigDecimal igst) {}
    public record Report(String month, List<Row> b2b, List<Row> b2c, List<Row> hsn) {
        public List<Row> rows() {
            var all = new ArrayList<>(b2b);
            all.addAll(b2c);
            all.addAll(hsn);
            return List.copyOf(all);
        }
    }

    private static final String MOVEMENTS = """
            with activity as (
              select i.customer_gstin_snapshot gstin, i.supply_type supply, l.hsn_snapshot hsn,
                     l.gst_rate rate, l.quantity qty, l.taxable_value taxable,
                     l.cgst_amount cgst, l.sgst_amount sgst, l.igst_amount igst
              from invoice_item l join invoice i on i.id = l.invoice_id
              where i.status = 'FINALIZED' and i.invoice_date >= ? and i.invoice_date < ?
              union all
              select i.customer_gstin_snapshot, i.supply_type, l.hsn_snapshot, l.gst_rate,
                     -r.quantity, -r.taxable_value, -r.cgst_amount, -r.sgst_amount, -r.igst_amount
              from credit_note_item r join credit_note n on n.id = r.credit_note_id
              join invoice i on i.id = n.invoice_id join invoice_item l on l.id = r.invoice_item_id
              where i.status = 'FINALIZED' and n.credit_date >= ? and n.credit_date < ?
            )
            """;
    private final JdbcTemplate jdbc;

    public GstReportService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Report monthly(YearMonth month) {
        return new Report(month.toString(),
                aggregate(month, "B2B", "gstin", "where gstin is not null and gstin <> ''"),
                aggregate(month, "B2C", "supply", "where gstin is null or gstin = ''"),
                aggregate(month, "HSN", "hsn || ' / ' || cast(rate as varchar(20)) || '%'", ""));
    }

    private List<Row> aggregate(YearMonth month, String section, String key, String filter) {
        var start = month.atDay(1);
        var end = month.plusMonths(1).atDay(1);
        return jdbc.query(MOVEMENTS + "select " + key + ", sum(qty), sum(taxable), sum(cgst), sum(sgst), sum(igst)"
                        + " from activity " + filter + " group by " + key + " order by 1",
                (rs, row) -> new Row(section, rs.getString(1), rs.getLong(2), rs.getBigDecimal(3),
                        rs.getBigDecimal(4), rs.getBigDecimal(5), rs.getBigDecimal(6)), start, end, start, end);
    }
}
