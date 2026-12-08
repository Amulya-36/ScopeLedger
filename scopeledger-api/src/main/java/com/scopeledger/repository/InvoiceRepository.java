package com.scopeledger.repository;

import com.scopeledger.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import com.scopeledger.entity.Types.InvoiceStatus;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    List<Invoice> findAllByClientId(Long clientId);
    List<Invoice> findAllByIssueDateBetweenOrderByInvoiceNumber(LocalDate start, LocalDate end);
    List<Invoice> findAllByStatusAndDueDateBefore(InvoiceStatus status, LocalDate date);
    Optional<Invoice> findByMilestoneId(Long milestoneId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select row from Invoice row where row.id = :id")
    Optional<Invoice> lockById(@Param("id") Long id);
}