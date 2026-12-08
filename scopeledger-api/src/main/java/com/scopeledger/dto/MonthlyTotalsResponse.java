package com.scopeledger.dto;

import java.math.BigDecimal;

public record MonthlyTotalsResponse(String month, BigDecimal revenue, BigDecimal pending, BigDecimal cgst, BigDecimal sgst, BigDecimal igst) {}