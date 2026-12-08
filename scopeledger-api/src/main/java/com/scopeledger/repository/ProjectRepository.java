package com.scopeledger.repository;

import com.scopeledger.entity.Project;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import com.scopeledger.entity.Types.ProjectStatus;


public interface ProjectRepository extends JpaRepository<Project, Long> {
    List<Project> findAllByClientId(Long clientId);
    long countByStatus(ProjectStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Project p where p.id = :id")
    Optional<Project> lockById(@Param("id") Long id);
}
