package com.scopeledger.repository;

import com.scopeledger.entity.Proposal;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProposalRepository extends JpaRepository<Proposal, Long> {
    List<Proposal> findAllByClientId(Long clientId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select row from Proposal row where row.id = :id")
    Optional<Proposal> lockById(@Param("id") Long id);
}