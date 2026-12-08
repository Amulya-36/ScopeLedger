package com.scopeledger.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class GstCalculatorService {
    public static final String GSTIN_PATTERN = "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]$";
    private static final Pattern GSTIN = Pattern.compile(GSTIN_PATTERN);
    public static final BigDecimal ZERO = new BigDecimal("0.00");
    private final AgencySettings agency;

    public record Tax(BigDecimal subtotal, BigDecimal cgstAmount, BigDecimal sgstAmount,
                      BigDecimal igstAmount, BigDecimal grandTotal, String effectiveStateCode) {}

    public Tax calculate(BigDecimal subtotal, BigDecimal gstRate, String clientGstin, String clientStateCode) {
        BigDecimal base = money(subtotal);
        String state = effectiveState(clientGstin, clientStateCode);
        BigDecimal tax = base.multiply(gstRate).movePointLeft(2);
        BigDecimal localTax = ZERO;
        BigDecimal interstateTax = ZERO;
        if (agency.getStateCode().equals(state)) {
            localTax = money(tax.divide(BigDecimal.valueOf(2)));
        } else {
            interstateTax = money(tax);
        }
        return new Tax(base, localTax, localTax, interstateTax, base.add(localTax).add(localTax).add(interstateTax), state);
    }

    public static String effectiveState(String gstin, String state) {
        if (gstin != null && GSTIN.matcher(gstin).matches()) return gstin.substring(0, 2);
        return state == null || state.isBlank() ? "36" : state;
    }

    public static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}