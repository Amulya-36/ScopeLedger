package com.scopeledger.repository;

import com.scopeledger.entity.Milestone;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;


import java.util.Optional;

public interface MilestoneRepository extends JpaRepository<Milestone, Long> {
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select row from Milestone row where row.id = :id")
    Optional<Milestone> lockById(@Param("id") Long id);
}