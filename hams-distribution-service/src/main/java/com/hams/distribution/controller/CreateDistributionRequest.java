package com.hams.distribution.controller;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateDistributionRequest(
        @NotBlank @Size(max = 30) String distributionCode,
        @NotNull @Positive Long beneficiaryId,
        @NotNull @Positive Long programId,
        @NotBlank @Size(max = 100) String assistanceType,
        @NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2)
        BigDecimal quantity,
        @Size(max = 50) String unit,
        @NotNull LocalDate distributionDate
) {
}