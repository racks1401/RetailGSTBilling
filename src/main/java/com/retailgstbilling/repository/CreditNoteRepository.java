package com.retailgstbilling.repository;

import com.retailgstbilling.model.CreditNote;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CreditNoteRepository extends JpaRepository<CreditNote, Long> {
    List<CreditNote> findByInvoiceIdOrderByIdAsc(long invoiceId);
}
