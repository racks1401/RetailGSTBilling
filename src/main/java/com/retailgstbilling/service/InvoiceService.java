package com.retailgstbilling.service;

import com.retailgstbilling.model.Invoice;
import com.retailgstbilling.model.Product;
import com.retailgstbilling.model.BatchAllocation;
import com.retailgstbilling.model.StockBatch;
import com.retailgstbilling.repository.BatchAllocationRepository;
import com.retailgstbilling.repository.StockBatchRepository;
import java.util.HashMap;
import com.retailgstbilling.repository.AppUserRepository;
import com.retailgstbilling.repository.CustomerRepository;
import com.retailgstbilling.repository.InvoiceRepository;
import com.retailgstbilling.repository.StoreSettingsRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

@Service
public class InvoiceService {
    public record LineRequest(long productId, int quantity, BigDecimal percentage, BigDecimal flatDiscount) {
        public LineRequest(long productId, int quantity) {
            this(productId, quantity, BigDecimal.ZERO, BigDecimal.ZERO);
        }
    }
    private record PricedLine(Product product, int quantity, TaxCalculator.LineTax tax) {}

    private final InvoiceRepository invoices;
    private final StoreSettingsRepository stores;
    private final CustomerRepository customers;
    private final AppUserRepository users;
    private final InventoryService inventory;
    private final TaxCalculator calculator;
    private final StockBatchRepository batches;
    private final BatchAllocationRepository allocations;

    public InvoiceService(InvoiceRepository invoices, StoreSettingsRepository stores, CustomerRepository customers,
                          AppUserRepository users, InventoryService inventory, TaxCalculator calculator,
                          StockBatchRepository batches, BatchAllocationRepository allocations) {
        this.invoices = invoices;
        this.stores = stores;
        this.customers = customers;
        this.users = users;
        this.inventory = inventory;
        this.calculator = calculator;
        this.batches = batches;
        this.allocations = allocations;
    }

    @Transactional
    public Invoice createInvoice(long customerId, LocalDate date, List<LineRequest> lines, String notes, String actor) {
        if (lines == null || lines.isEmpty() || date == null) {
            throw new BillingException("Choose an invoice date and at least one product");
        }
        var store = stores.findFirstByOrderByIdAsc().orElseThrow(() -> new BillingException("Store settings missing"));
        var customer = customers.findById(customerId).orElseThrow(() -> new BillingException("Customer not found"));
        var user = users.findByUsername(actor).filter(u -> u.isActive())
                .orElseThrow(() -> new BillingException("An active user is required"));
        var needed = new TreeMap<Long, Long>();
        for (LineRequest line : lines) {
            if (line == null || line.quantity() <= 0) {
                throw new BillingException("Every item needs a positive quantity");
            }
            needed.merge(line.productId(), (long) line.quantity(), Long::sum);
        }
        var products = new TreeMap<Long, Product>();
        var available = new HashMap<Long, List<StockBatch>>();
        LocalDate today = LocalDate.now();
        LocalDate expiryCutoff = date.isAfter(today) ? date : today;
        needed.forEach((id, quantity) -> {
            Product product = inventory.lockProduct(id);
            if (!product.isActive() || product.getStockQty() < quantity) {
                throw new BillingException("Insufficient available stock for " + product.getSku());
            }
            List<StockBatch> stock = batches.available(id, expiryCutoff);
            if (stock.stream().mapToLong(StockBatch::getRemainingQty).sum() < quantity) {
                throw new BillingException("Insufficient unexpired stock for " + product.getSku());
            }
            available.put(id, stock);
            products.put(id, product);
        });

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal cgst = BigDecimal.ZERO;
        BigDecimal sgst = BigDecimal.ZERO;
        BigDecimal igst = BigDecimal.ZERO;
        var priced = new ArrayList<PricedLine>();
        for (LineRequest line : lines) {
            var product = products.get(line.productId());
            var tax = calculator.calculate(store.getStateCode(), customer.getStateCode(), line.quantity(),
                    product.getUnitPrice(), product.getGstRate(), line.percentage(), line.flatDiscount());
            priced.add(new PricedLine(product, line.quantity(), tax));
            subtotal = subtotal.add(tax.taxableValue());
            cgst = cgst.add(tax.cgstAmount());
            sgst = sgst.add(tax.sgstAmount());
            igst = igst.add(tax.igstAmount());
        }
        var invoice = new Invoice(store.takeInvoiceNumber(), customer, date, priced.getFirst().tax().supplyType(),
                subtotal, cgst, sgst, igst, subtotal.add(cgst).add(sgst).add(igst), notes, user);
        invoice.applyRoundOff();
        for (PricedLine line : priced) {
            var tax = line.tax();
            invoice.addItem(line.product(), line.quantity(), tax.taxableValue(), tax.cgstAmount(),
                    tax.sgstAmount(), tax.igstAmount(), tax.lineTotal());
            inventory.sell(line.product(), line.quantity(), invoice.getInvoiceNumber());
        }
        invoices.save(invoice);
        var items = invoice.getItems();
        for (var item : items) {
            int remaining = item.getQuantity();
            for (StockBatch batch : available.get(item.getProduct().getId())) {
                int take = Math.min(remaining, batch.getRemainingQty());
                if (take > 0) {
                    batch.changeQuantity(-take);
                    allocations.save(new BatchAllocation(item, batch, take));
                    remaining -= take;
                }
                if (remaining == 0) break;
            }
        }
        return invoice;
    }
}
