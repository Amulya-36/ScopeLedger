package com.scopeledger.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record ProposalRequest(@NotNull Long clientId, @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 10000) String rawRequirementNotes, @NotBlank @Size(max = 20000) String aiGeneratedScope,
        @NotNull @DecimalMin("0.01") @Digits(integer = 15, fraction = 2) BigDecimal estimatedAmount,
        @NotNull LocalDate validUntil, @Min(1) @Max(3650) Integer estimatedDays,
        @NotEmpty @Size(max = 30) List<@NotNull @Valid PlannedMilestoneRequest> milestones) {}