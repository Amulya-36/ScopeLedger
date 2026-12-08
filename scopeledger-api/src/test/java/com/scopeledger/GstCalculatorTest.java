package com.scopeledger;

import com.scopeledger.service.AgencySettings;
import com.scopeledger.service.GstCalculatorService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class GstCalculatorTest {
    @Test
    void usesValidGstinFirstAndFallsBackToBillingState() {
        var agency = new AgencySettings();
        agency.setStateCode("36");
        var service = new GstCalculatorService(agency);
        var local = service.calculate(new BigDecimal("100.50"), new BigDecimal("18.00"), null, null);
        assertThat(local.cgstAmount()).isEqualByComparingTo("9.05");
        assertThat(local.sgstAmount()).isEqualByComparingTo("9.05");
        assertThat(local.grandTotal()).isEqualByComparingTo("118.60");
        var interstate = service.calculate(new BigDecimal("100.50"), new BigDecimal("18.00"), "invalid", "29");
        assertThat(interstate.igstAmount()).isEqualByComparingTo("18.09");
        assertThat(interstate.grandTotal()).isEqualByComparingTo("118.59");
        assertThat(GstCalculatorService.effectiveState("36AABCU9603R1ZM", "29")).isEqualTo("36");
    }
}