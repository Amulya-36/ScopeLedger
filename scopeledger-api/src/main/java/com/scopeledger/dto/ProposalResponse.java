package com.scopeledger.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.List;
import com.scopeledger.entity.Types.*;

public record ProposalResponse(Long id, Long clientId, String clientName, String title, String rawRequirementNotes, String aiGeneratedScope,
        BigDecimal estimatedAmount, BigDecimal gstRate, ProposalStatus status, LocalDate validUntil, Instant createdAt,
        int estimatedDays, List<PlannedMilestoneResponse> milestones) {}