package com.scopeledger.dto;

import jakarta.validation.constraints.*;

public record GenerateProposalRequest(@NotBlank @Size(max = 10000) String rawRequirementNotes) {}