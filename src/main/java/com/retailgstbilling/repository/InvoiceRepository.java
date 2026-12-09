package com.retailgstbilling.repository;

import com.retailgstbilling.model.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;


public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

}
