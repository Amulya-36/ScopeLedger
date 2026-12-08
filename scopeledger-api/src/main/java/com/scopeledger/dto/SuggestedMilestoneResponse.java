package com.scopeledger.dto;

import java.math.BigDecimal;

public record SuggestedMilestoneResponse(String title, String description, BigDecimal percentageSplit) {}