package com.scopeledger.dto;

import com.scopeledger.service.GstCalculatorService;
import jakarta.validation.constraints.*;

public record ClientRequest(@NotBlank @Size(max = 255) String companyName, @NotBlank @Size(max = 255) String contactPerson,
        @NotBlank @Email @Size(max = 255) String email, @NotBlank @Size(min = 8, max = 72) String password,
        @Pattern(regexp = "[+0-9() .-]{7,25}") String phone,
        @Pattern(regexp = GstCalculatorService.GSTIN_PATTERN) String gstin,
        @Pattern(regexp = "[0-9]{2}") String stateCode, @Size(max = 12000) String billingAddress) {}