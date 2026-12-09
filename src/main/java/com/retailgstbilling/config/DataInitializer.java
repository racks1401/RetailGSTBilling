package com.retailgstbilling.config;

import com.retailgstbilling.model.*;
import com.retailgstbilling.repository.AppUserRepository;
import com.retailgstbilling.repository.CustomerRepository;
import com.retailgstbilling.repository.StoreSettingsRepository;
import com.retailgstbilling.service.InventoryService;
import com.retailgstbilling.service.InvoiceService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
@org.springframework.core.annotation.Order(0)
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements ApplicationRunner {
    private final StoreSettingsRepository stores;
    private final CustomerRepository customers;
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final InventoryService inventory;
    private final InvoiceService invoices;
    private final String adminPassword;
    private final String staffPassword;

    public DataInitializer(StoreSettingsRepository stores, CustomerRepository customers, AppUserRepository users,
                           PasswordEncoder encoder, InventoryService inventory, InvoiceService invoices,
                           @Value("${app.seed.admin-password:RetailDemoAdmin}") String adminPassword,
                           @Value("${app.seed.staff-password:RetailDemoStaff}") String staffPassword) {
        this.stores = stores;
        this.customers = customers;
        this.users = users;
        this.encoder = encoder;
        this.inventory = inventory;
        this.invoices = invoices;
        this.adminPassword = adminPassword;
        this.staffPassword = staffPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (stores.count() > 0) return;
        LocalDate today = LocalDate.now();
        stores.save(new StoreSettings("Patna Stationery House", "10AABCP1234F1Z5", "10",
                "18 Exhibition Road, Patna", "INV-" + today.getYear() + "-", 1));
        users.save(new AppUser("admin", encoder.encode(adminPassword), "Store administrator", AppUser.Role.ADMIN, true));
        users.save(new AppUser("staff", encoder.encode(staffPassword), "Sales counter", AppUser.Role.STAFF, true));

        Product notebook = product("NB-A5", "A5 ruled notebook", "Stationery", "482020", "book", "48.00", 12, 65, 10);
        Product cable = product("CB-USBC", "USB-C cable", "Electronics", "854442", "pcs", "199.00", 18, 18, 5);
        Product tea = product("TEA-250", "Assam tea 250 g", "Grocery", "090230", "pack", "95.50", 5, 24, 6);
        Product lamp = product("LT-DESK", "Desk lamp", "Electronics", "940520", "pcs", "585.00", 18, 5, 5);
        product("PN-BLUE", "Blue ball pens", "Stationery", "960810", "box", "85.00", 18, 22, 6);
        product("FL-A4", "A4 file folder", "Stationery", "482030", "pcs", "35.00", 12, 8, 10);
        product("PA-500", "Printer paper 500 sheets", "Stationery", "480256", "ream", "260.00", 12, 30, 8);
        product("MS-USB", "Wired mouse", "Electronics", "847160", "pcs", "315.00", 18, 12, 4);
        product("KY-USB", "Office keyboard", "Electronics", "847160", "pcs", "540.00", 18, 8, 3);
        product("RC-1KG", "Packaged rice 1 kg", "Grocery", "100630", "bag", "72.00", 5, 40, 10);
        product("SP-100", "Cumin seeds 100 g", "Grocery", "090931", "pack", "42.00", 5, 32, 6);
        product("BK-A4", "Drawing book", "Stationery", "482020", "book", "60.00", 12, 12, 4);

        var meera = customer("Meera Sinha", "10", null, "Boring Road, Patna");
        var pune = customer("Deccan Office Supplies", "27", "27AABCD2345F1Z6", "Shivajinagar, Pune");
        var delhi = customer("Nisha Verma", "07", null, "Lajpat Nagar, New Delhi");
        var local = customer("Magadh Traders", "10", "10AABCM3456G1Z2", "Kankarbagh, Patna");
        customer("Kosi Books", "10", "10AABCK4567H1Z3", "Station Road, Purnia");
        bill(meera, today.minusDays(3), notebook, 2, tea, 1);
        bill(pune, today.minusDays(2), cable, 3, lamp, 1);
        bill(delhi, today.minusDays(1), notebook, 4, cable, 1);
        bill(local, today, tea, 3, notebook, 2);
    }

    private Product product(String sku, String name, String category, String hsn, String unit,
                            String price, int rate, int stock, int reorder) {
        return inventory.saveProduct(null, new Product(sku, name, category, hsn, unit, new BigDecimal(price),
                BigDecimal.valueOf(rate), stock, reorder, true));
    }

    private Customer customer(String name, String state, String gstin, String address) {
        return customers.save(new Customer(name, null, null, gstin, state, address));
    }

    private void bill(Customer customer, LocalDate date, Product first, int firstQty, Product second, int secondQty) {
        invoices.createInvoice(customer.getId(), date, List.of(new InvoiceService.LineRequest(first.getId(), firstQty),
                new InvoiceService.LineRequest(second.getId(), secondQty)), null, "staff");
    }
}
