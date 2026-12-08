package com.scopeledger.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardResponse(BigDecimal totalRevenue, BigDecimal pendingReceivables, long activeProjects,
        BigDecimal totalGstCollected, List<MonthlyTotalsResponse> monthlySeries) {}