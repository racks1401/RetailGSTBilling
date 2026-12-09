package com.retailgstbilling.service;

import com.retailgstbilling.model.CreditNote;
import com.retailgstbilling.model.CreditNoteItem;
import com.retailgstbilling.model.Invoice;
import com.retailgstbilling.model.InvoiceItem;
import com.retailgstbilling.repository.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreditNoteService {
    private record ReturnLine(InvoiceItem item, int quantity, int previous, BigDecimal taxable,
                              BigDecimal cgst, BigDecimal sgst, BigDecimal igst) {}

    private final InvoiceRepository invoices;
    private final StoreSettingsRepository stores;
    private final AppUserRepository users;
    private final CreditNoteRepository notes;
    private final CreditNoteItemRepository items;
    private final BatchAllocationRepository allocations;
    private final InventoryService inventory;

    public CreditNoteService(InvoiceRepository invoices, StoreSettingsRepository stores, AppUserRepository users,
                             CreditNoteRepository notes, CreditNoteItemRepository items,
                             BatchAllocationRepository allocations, InventoryService inventory) {
        this.invoices = invoices;
        this.stores = stores;
        this.users = users;
        this.notes = notes;
        this.items = items;
        this.allocations = allocations;
        this.inventory = inventory;
    }

    @Transactional
    public CreditNote issue(long invoiceId, LocalDate date, Map<Long, Integer> quantities, String actor) {
        stores.findFirstByOrderByIdAsc().orElseThrow(() -> new BillingException("Store settings missing"));
        var invoice = invoices.findDetailedById(invoiceId).orElseThrow(() -> new BillingException("Invoice not found"));
        if (invoice.getStatus() != Invoice.Status.FINALIZED || date == null || date.isBefore(invoice.getInvoiceDate())
                || date.isAfter(LocalDate.now()) || quantities.isEmpty()) {
            throw new BillingException("Choose a valid date and items from a finalized invoice");
        }
        var user = users.findByUsername(actor).filter(u -> u.isActive())
                .orElseThrow(() -> new BillingException("An active user is required"));
        var lines = new ArrayList<ReturnLine>();
        boolean fullyReturned = true;
        for (InvoiceItem item : invoice.getItems()) {
            int quantity = quantities.getOrDefault(item.getId(), 0);
            int previous = items.findByInvoiceItemId(item.getId()).stream().mapToInt(CreditNoteItem::getQuantity).sum();
            if (quantity < 0 || quantity > item.getQuantity() - previous) {
                throw new BillingException("Return exceeds the remaining quantity for " + item.getProductNameSnapshot());
            }
            fullyReturned &= previous + quantity == item.getQuantity();
            if (quantity == 0) continue;
            lines.add(new ReturnLine(item, quantity, previous, share(item.getTaxableValue(), item, previous, quantity),
                    share(item.getCgstAmount(), item, previous, quantity),
                    share(item.getSgstAmount(), item, previous, quantity),
                    share(item.getIgstAmount(), item, previous, quantity)));
        }
        if (lines.isEmpty() || lines.size() != quantities.values().stream().filter(q -> q != 0).count()) {
            throw new BillingException("Choose a positive quantity for a line on this invoice");
        }

        BigDecimal taxable = BigDecimal.ZERO, cgst = BigDecimal.ZERO, sgst = BigDecimal.ZERO, igst = BigDecimal.ZERO;
        for (var line : lines) {
            taxable = taxable.add(line.taxable());
            cgst = cgst.add(line.cgst());
            sgst = sgst.add(line.sgst());
            igst = igst.add(line.igst());
        }
        BigDecimal rounding = fullyReturned ? invoice.getRoundOff() : BigDecimal.ZERO;
        String number = String.format(Locale.ROOT, "CN-%06d", notes.count() + 1);
        var note = notes.save(new CreditNote(invoice, number, date, user, taxable, cgst, sgst, igst,
                rounding, taxable.add(cgst).add(sgst).add(igst).add(rounding)));
        for (var line : lines) {
            restoreBatches(line, number);
            items.save(new CreditNoteItem(note, line.item(), line.quantity(), line.taxable(),
                    line.cgst(), line.sgst(), line.igst()));
        }
        return note;
    }

    private BigDecimal share(BigDecimal amount, InvoiceItem item, int previous, int quantity) {
        // Subtract cumulative shares so the last return reverses every paise.
        var units = BigDecimal.valueOf(item.getQuantity());
        return amount.multiply(BigDecimal.valueOf(previous + quantity)).divide(units, 2, RoundingMode.HALF_UP)
                .subtract(amount.multiply(BigDecimal.valueOf(previous)).divide(units, 2, RoundingMode.HALF_UP));
    }

    private void restoreBatches(ReturnLine line, String reference) {
        var product = inventory.lockProduct(line.item().getProduct().getId());
        int skip = line.previous();
        int remaining = line.quantity();
        for (var allocation : allocations.findByInvoiceItemIdOrderByIdAsc(line.item().getId())) {
            int alreadyReturned = Math.min(skip, allocation.getQuantity());
            skip -= alreadyReturned;
            int restore = Math.min(remaining, allocation.getQuantity() - alreadyReturned);
            allocation.getBatch().changeQuantity(restore);
            remaining -= restore;
            if (remaining == 0) break;
        }
        if (remaining != 0) throw new BillingException("Invoice batch history is incomplete");
        inventory.returnStock(product, line.quantity(), reference);
    }
}
