package com.retailgstbilling.controller;

import com.retailgstbilling.service.GstReportService;
import java.time.YearMonth;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/reports")
public class GstReportController {
    private final GstReportService reports;

    public GstReportController(GstReportService reports) { this.reports = reports; }

    @GetMapping
    String preview(@RequestParam(required = false) YearMonth month, Model model) {
        model.addAttribute("report", reports.monthly(month == null ? YearMonth.now() : month));
        return "report";
    }

    @GetMapping(value = "/gst.json", produces = "application/json")
    ResponseEntity<GstReportService.Report> json(@RequestParam YearMonth month) {
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, attachment(month, "json"))
                .body(reports.monthly(month));
    }

    @GetMapping(value = "/gst.csv", produces = "text/csv")
    ResponseEntity<String> csv(@RequestParam YearMonth month) {
        var csv = new StringBuilder("section,key,quantity,taxable,cgst,sgst,igst\r\n");
        for (var row : reports.monthly(month).rows()) {
            csv.append(row.section()).append(",\"").append(row.key().replace("\"", "\"\"")).append("\",")
                    .append(row.quantity()).append(',').append(row.taxable().toPlainString()).append(',')
                    .append(row.cgst().toPlainString()).append(',').append(row.sgst().toPlainString()).append(',')
                    .append(row.igst().toPlainString()).append("\r\n");
        }
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, attachment(month, "csv")).body(csv.toString());
    }

    private String attachment(YearMonth month, String extension) {
        return "attachment; filename=\"gst-" + month + "." + extension + "\"";
    }
}
