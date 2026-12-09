package com.retailgstbilling.repository;

import com.retailgstbilling.model.StockBatch;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StockBatchRepository extends JpaRepository<StockBatch, Long> {
    @Query("""
            select b from StockBatch b where b.product.id = :productId and b.remainingQty > 0
            and (b.expiryDate is null or b.expiryDate >= :date)
            order by b.expiryDate asc nulls last, b.createdAt, b.id
            """)
    List<StockBatch> available(long productId, LocalDate date);

    List<StockBatch> findByProductIdOrderByCreatedAtAscIdAsc(long productId);
    boolean existsByProductIdAndBatchNumber(long productId, String batchNumber);
}
