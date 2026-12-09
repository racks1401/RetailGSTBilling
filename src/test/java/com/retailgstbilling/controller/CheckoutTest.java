package com.retailgstbilling.controller;

import com.retailgstbilling.repository.CustomerRepository;
import com.retailgstbilling.repository.InvoiceRepository;
import com.retailgstbilling.repository.ProductRepository;
import com.retailgstbilling.repository.StockMovementRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:checkout;MODE=PostgreSQL", "app.seed.enabled=true"})
@AutoConfigureMockMvc
class CheckoutTest {
    @Autowired MockMvc web;
    @Autowired InvoiceRepository invoices;
    @Autowired CustomerRepository customers;
    @Autowired ProductRepository products;
    @Autowired StockMovementRepository movements;

    @Test
    void authenticatedCheckoutKeepsNumberingAndRollsBackARejectedBasket() throws Exception {
        web.perform(get("/invoices")).andExpect(status().is3xxRedirection());
        var login = web.perform(get("/login")).andExpect(status().isOk()).andReturn();
        var session = (MockHttpSession) login.getRequest().getSession();
        var signedIn = web.perform(post("/login").session(session).param("_csrf", csrf(login))
                        .param("username", "staff").param("password", "RetailDemoStaff"))
                .andExpect(redirectedUrl("/")).andReturn();
        session = (MockHttpSession) signedIn.getRequest().getSession();
        for (String route : new String[]{"/", "/customers", "/products", "/invoices", "/invoices/new"}) {
            web.perform(get(route).session(session)).andExpect(status().isOk());
        }
        String month = java.time.YearMonth.now().toString();
        web.perform(get("/reports").session(session).param("month", month)).andExpect(status().isOk());
        web.perform(get("/reports/gst.json").session(session).param("month", month))
                .andExpect(status().isOk()).andExpect(jsonPath("$.month").value(month));
        web.perform(get("/reports/gst.csv").session(session).param("month", month))
                .andExpect(status().isOk()).andExpect(header().string("Content-Type", org.hamcrest.Matchers.startsWith("text/csv")));
        var form = web.perform(get("/invoices/new").session(session)).andReturn();
        var notebook = products.findBySku("NB-A5").orElseThrow();
        var lamp = products.findBySku("LT-DESK").orElseThrow();
        long customerId = customers.findAll().stream().filter(c -> c.getName().equals("Meera Sinha"))
                .findFirst().orElseThrow().getId();
        web.perform(post("/invoices").session(session)).andExpect(status().isForbidden());
        long ledgerCount = movements.count();
        web.perform(post("/invoices").session(session).param("_csrf", csrf(form))
                        .param("customerId", String.valueOf(customerId)).param("date", "2026-10-10")
                        .param("productId", notebook.getId().toString(), lamp.getId().toString())
                        .param("quantity", "1", "9999"))
                .andExpect(status().isOk()).andExpect(model().attributeExists("error"));
        assertThat(invoices.count()).isEqualTo(4);
        assertThat(movements.count()).isEqualTo(ledgerCount);
        assertThat(products.findById(notebook.getId()).orElseThrow().getStockQty()).isEqualTo(notebook.getStockQty());

        for (int seq = 5; seq <= 6; seq++) {
            var result = web.perform(post("/invoices").session(session).param("_csrf", csrf(form))
                            .param("customerId", String.valueOf(customerId)).param("date", "2026-10-10")
                            .param("productId", notebook.getId().toString()).param("quantity", "1"))
                    .andExpect(status().is3xxRedirection()).andReturn();
            String url = result.getResponse().getRedirectedUrl();
            web.perform(get(url + "/print").session(session)).andExpect(status().isOk());
            long id = Long.parseLong(url.substring(url.lastIndexOf('/') + 1));
            var invoice = invoices.findById(id).orElseThrow();
            assertThat(invoice.getInvoiceNumber()).endsWith("00000" + seq);
            assertThat(invoice.getCgstTotal()).isEqualByComparingTo("2.88");
            assertThat(invoice.getSgstTotal()).isEqualByComparingTo("2.88");
        }
    }

    private String csrf(MvcResult view) {
        return ((CsrfToken) view.getRequest().getAttribute(CsrfToken.class.getName())).getToken();
    }
}
