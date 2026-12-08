package com.scopeledger.dto;

import java.time.LocalDate;
import java.util.List;
import com.scopeledger.entity.Types.*;

public record ProjectResponse(Long id, Long clientId, String clientName, Long proposalId, String projectName, LocalDate startDate,
        LocalDate deadline, ProjectStatus status, List<MilestoneResponse> milestones) {}