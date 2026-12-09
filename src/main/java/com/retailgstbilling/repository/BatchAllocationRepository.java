package com.retailgstbilling.repository;

import com.retailgstbilling.model.BatchAllocation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BatchAllocationRepository extends JpaRepository<BatchAllocation, Long> {
    List<BatchAllocation> findByInvoiceItemIdOrderByIdAsc(long invoiceItemId);
}
