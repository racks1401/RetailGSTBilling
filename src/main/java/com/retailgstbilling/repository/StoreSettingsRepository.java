package com.retailgstbilling.repository;

import com.retailgstbilling.model.StoreSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;

public interface StoreSettingsRepository extends JpaRepository<StoreSettings, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<StoreSettings> findFirstByOrderByIdAsc();
}
