package com.scopeledger.repository;

import com.scopeledger.entity.Client;
import com.scopeledger.entity.Types.LeadStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, Long> {
    Optional<Client> findByUserId(Long userId);

    @Modifying
    @Query("update Client c set c.leadStatus = :next where c.id = :id and c.leadStatus = :current")
    void advanceLead(@Param("id") Long id, @Param("current") LeadStatus current, @Param("next") LeadStatus next);

    @Modifying
    @Query("update Client c set c.leadStatus = :status where c.id = :id")
    void setLeadStatus(@Param("id") Long id, @Param("status") LeadStatus status);
}