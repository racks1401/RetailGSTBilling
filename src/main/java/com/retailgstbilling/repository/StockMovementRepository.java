package com.retailgstbilling.repository;

import com.retailgstbilling.model.StockMovement;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {
    @EntityGraph(attributePaths = "product")
    List<StockMovement> findTop50ByOrderByIdDesc();
}
