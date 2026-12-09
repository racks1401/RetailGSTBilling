package com.retailgstbilling.repository;

import com.retailgstbilling.model.CreditNoteItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditNoteItemRepository extends JpaRepository<CreditNoteItem, Long> {
    List<CreditNoteItem> findByInvoiceItemId(long invoiceItemId);
}
