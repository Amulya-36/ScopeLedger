package com.scopeledger.dto;

import java.math.BigDecimal;

public record PlannedMilestoneResponse(Long id, String title, String description, BigDecimal percentageSplit, BigDecimal amount, int sortOrder) {}