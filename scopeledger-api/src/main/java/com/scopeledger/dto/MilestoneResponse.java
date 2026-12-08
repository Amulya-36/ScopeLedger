package com.scopeledger.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import com.scopeledger.entity.Types.*;

public record MilestoneResponse(Long id, String title, String description, String deliverableUrl, BigDecimal amount, LocalDate dueDate, MilestoneStatus status, boolean billed) {}