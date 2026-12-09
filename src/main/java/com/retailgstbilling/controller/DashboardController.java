package com.retailgstbilling.controller;

import com.retailgstbilling.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {
    private final ProductRepository products;
    private final InvoiceRepository invoices;
    private final CustomerRepository customers;
    private final StoreSettingsRepository stores;

    public DashboardController(ProductRepository products, InvoiceRepository invoices, CustomerRepository customers,
                               StoreSettingsRepository stores) {
        this.products = products;
        this.invoices = invoices;
        this.customers = customers;
        this.stores = stores;
    }

    @GetMapping("/login")
    String login() { return "login"; }

    @GetMapping("/")
    String dashboard(Model model) {
        model.addAttribute("productCount", products.count());
        model.addAttribute("invoiceCount", invoices.count());
        model.addAttribute("customerCount", customers.count());
        model.addAttribute("alerts", products.lowStock());
        model.addAttribute("recentInvoices", invoices.findTop6ByOrderByInvoiceDateDescIdDesc());
        model.addAttribute("store", stores.findAll(Sort.by("id")).stream().findFirst().orElse(null));
        return "dashboard";
    }
}
