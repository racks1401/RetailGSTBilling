package com.retailgstbilling.controller;

import com.retailgstbilling.model.Product;
import com.retailgstbilling.repository.*;
import com.retailgstbilling.service.BillingException;
import com.retailgstbilling.service.InvoiceService;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequestMapping("/invoices")
public class InvoiceController {
    private final InvoiceRepository invoices;
    private final CustomerRepository customers;
    private final ProductRepository products;
    private final StoreSettingsRepository stores;
    private final InvoiceService service;

    public InvoiceController(InvoiceRepository invoices, CustomerRepository customers, ProductRepository products,
                             StoreSettingsRepository stores, InvoiceService service) {
        this.invoices = invoices;
        this.customers = customers;
        this.products = products;
        this.stores = stores;
        this.service = service;
    }

    @GetMapping
    String list(@RequestParam(required=false) LocalDate from, @RequestParam(required=false) LocalDate to,
                @RequestParam(required=false) Long customerId, Model model) {
        var rows = invoices.findByInvoiceDateBetweenOrderByInvoiceDateDescIdDesc(
                from == null ? LocalDate.of(1, 1, 1) : from, to == null ? LocalDate.of(9999, 12, 31) : to);
        model.addAttribute("invoices", rows.stream().filter(i -> customerId == null || customerId.equals(i.getCustomer().getId())).toList());
        model.addAttribute("customers", customers.findAll(Sort.by("name")));
        return "invoices";
    }

    @GetMapping("/new")
    String builder(Model model) {
        model.addAttribute("customers", customers.findAll(Sort.by("name")));
        model.addAttribute("products", products.findAll(Sort.by("name")).stream().filter(Product::isActive).toList());
        model.addAttribute("today", LocalDate.now());
        model.addAttribute("store", stores.findAll(Sort.by("id")).stream().findFirst().orElse(null));
        return "invoice-form";
    }

    @PostMapping
    String create(@RequestParam long customerId, @RequestParam LocalDate date, @RequestParam List<Long> productId,
                  @RequestParam List<Integer> quantity,
                  @RequestParam(required=false) List<BigDecimal> percentage,
                  @RequestParam(required=false) List<BigDecimal> flatDiscount,
                  @RequestParam(defaultValue="") String notes,
                  Principal actor, Model model) {
        try {
            if (productId.size() != quantity.size() || (percentage != null && percentage.size() != quantity.size())
                    || (flatDiscount != null && flatDiscount.size() != quantity.size()) || notes.length() > 500) {
                throw new BillingException("Check the invoice items and notes");
            }
            var lines = new ArrayList<InvoiceService.LineRequest>();
            for (int i = 0; i < productId.size(); i++) {
                lines.add(new InvoiceService.LineRequest(productId.get(i), quantity.get(i),
                        percentage == null ? BigDecimal.ZERO : percentage.get(i),
                        flatDiscount == null ? BigDecimal.ZERO : flatDiscount.get(i)));
            }
            var invoice = service.createInvoice(customerId, date, lines, notes, actor.getName());
            return "redirect:/invoices/" + invoice.getId();
        } catch (BillingException ex) {
            model.addAttribute("error", ex.getMessage());
            return builder(model);
        }
    }

    @GetMapping({"/{id}", "/{id}/print"})
    String detail(@PathVariable long id, Model model) {
        model.addAttribute("invoice", invoices.findDetailedById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND)));
        model.addAttribute("store", stores.findAll(Sort.by("id")).stream().findFirst().orElseThrow());
        return "invoice";
    }
}
