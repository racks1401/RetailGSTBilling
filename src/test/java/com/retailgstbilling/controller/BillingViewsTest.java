package com.retailgstbilling.controller;

import com.retailgstbilling.model.Customer;
import com.retailgstbilling.model.Product;
import com.retailgstbilling.model.AppUser;
import com.retailgstbilling.model.StoreSettings;
import com.retailgstbilling.repository.AppUserRepository;
import com.retailgstbilling.repository.StoreSettingsRepository;
import com.retailgstbilling.repository.CustomerRepository;
import com.retailgstbilling.service.InventoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:view-tests;MODE=PostgreSQL")
@AutoConfigureMockMvc(addFilters = false)
class BillingViewsTest {
    @Autowired MockMvc web;
    @Autowired InventoryService inventory;
    @Autowired CustomerRepository customers;
    @Autowired StoreSettingsRepository stores;
    @Autowired AppUserRepository users;

    @Test
    void rendersCatalogAndCustomerFormsAndInvoiceBuilder() throws Exception {
        var product = inventory.saveProduct(null, new Product("VIEW-1", "Power cable", "Accessories", "8544", "pcs",
                BigDecimal.TEN, new BigDecimal("18"), 1, 2, true));
        var customer = customers.save(new Customer("Patna Supplies", null, null, null, "10", "Patna"));
        web.perform(get("/")).andExpect(status().isOk()).andExpect(content().string(containsString("Power cable")));
        web.perform(get("/products").param("edit", product.getId().toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Edit product")));
        web.perform(get("/customers").param("edit", customer.getId().toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Edit customer")));
        web.perform(get("/invoices/new")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Power cable")));
        web.perform(get("/invoices")).andExpect(status().isOk());
        stores.save(new StoreSettings("Cable Shop", "10AAAAA0000A1Z1", "10", "Patna", "C-", 1));
        users.save(new AppUser("seller", "test", "Seller", AppUser.Role.STAFF, true));
        var location = web.perform(post("/invoices").principal(() -> "seller")
                        .param("customerId", customer.getId().toString()).param("date", "2026-10-01")
                        .param("productId", product.getId().toString()).param("quantity", "1"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse().getRedirectedUrl();
        web.perform(get(location + "/print")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Power cable")))
                .andExpect(content().string(containsString("12.00")));
    }
}
