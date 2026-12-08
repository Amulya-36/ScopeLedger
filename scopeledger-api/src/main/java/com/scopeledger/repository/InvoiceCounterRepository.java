package com.scopeledger.repository;

import com.scopeledger.entity.InvoiceCounter;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;


import java.util.Optional;

public interface InvoiceCounterRepository extends JpaRepository<InvoiceCounter, Integer> {
    @Modifying
    @Query(value = "INSERT INTO invoice_counters (invoice_year, last_number) VALUES (:year, 0) ON DUPLICATE KEY UPDATE last_number = last_number", nativeQuery = true)
    void ensureYear(@Param("year") Integer year);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select row from InvoiceCounter row where row.year = :id")
    Optional<InvoiceCounter> lockById(@Param("id") Integer id);
}
