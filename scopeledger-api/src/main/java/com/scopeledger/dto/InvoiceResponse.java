package com.scopeledger.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import com.scopeledger.entity.Types.*;

public record InvoiceResponse(Long id, String invoiceNumber, Long clientId, String clientName, Long milestoneId, String gstin,
        String stateCode, String sacCode, BigDecimal subtotal, BigDecimal cgstAmount, BigDecimal sgstAmount,
        BigDecimal igstAmount, BigDecimal grandTotal, InvoiceStatus status, LocalDate issueDate, LocalDate dueDate) {}