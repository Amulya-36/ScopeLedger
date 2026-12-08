package com.scopeledger.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public record PlannedMilestoneRequest(@NotBlank @Size(max = 255) String title, @NotBlank @Size(max = 2000) String description,
        @NotNull @DecimalMin("0.01") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2) BigDecimal percentageSplit) {}