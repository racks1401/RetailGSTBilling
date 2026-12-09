package com.retailgstbilling.controller;

import com.retailgstbilling.model.Customer;
import com.retailgstbilling.repository.CustomerRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/customers")
public class CustomerController {
    private final CustomerRepository customers;

    public CustomerController(CustomerRepository customers) { this.customers = customers; }

    public record CustomerForm(Long id, @NotBlank @Size(max=255) String name, @Size(max=30) String phone,
            @Email @Size(max=255) String email, @Pattern(regexp="|[0-9A-Z]{15}") String gstin,
            @NotNull @Pattern(regexp="[0-9]{2}") String stateCode, @NotBlank @Size(max=500) String billingAddress) {}

    @GetMapping
    String list(@RequestParam(required=false) Long edit, Model model) {
        model.addAttribute("customers", customers.findAll(Sort.by("name")));
        model.addAttribute("editing", edit == null ? null : customers.findById(edit).orElse(null));
        return "customers";
    }

    @PostMapping
    String save(@Valid @ModelAttribute CustomerForm form, BindingResult errors, Model model) {
        if (errors.hasErrors()) {
            list(null, model);
            model.addAttribute("error", "Check the customer details, state code and optional GSTIN");
            model.addAttribute("editing", form);
            return "customers";
        }
        String gstin = form.gstin() == null || form.gstin().isBlank() ? null : form.gstin();
        Customer customer;
        if (form.id() == null) {
            customer = new Customer(form.name(), form.phone(), form.email(), gstin, form.stateCode(), form.billingAddress());
        } else {
            customer = customers.findById(form.id()).orElseThrow();
            customer.update(form.name(), form.phone(), form.email(), gstin, form.stateCode(), form.billingAddress());
        }
        customers.save(customer);
        return "redirect:/customers";
    }
}
