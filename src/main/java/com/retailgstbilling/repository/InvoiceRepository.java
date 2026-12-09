package com.retailgstbilling.repository;

import com.retailgstbilling.model.Invoice;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    @EntityGraph(attributePaths = {"customer", "createdBy", "items"})
    Optional<Invoice> findDetailedById(long id);

    @EntityGraph(attributePaths = "customer")
    List<Invoice> findTop6ByOrderByInvoiceDateDescIdDesc();

    @EntityGraph(attributePaths = "customer")
    List<Invoice> findByInvoiceDateBetweenOrderByInvoiceDateDescIdDesc(
            LocalDate from, LocalDate to);
}
