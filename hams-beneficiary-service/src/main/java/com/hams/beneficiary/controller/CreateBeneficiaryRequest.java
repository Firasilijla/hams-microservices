package com.hams.beneficiary.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateBeneficiaryRequest(
        @NotBlank @Size(max = 30) String beneficiaryCode,
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Size(max = 255) String address,
        @NotNull @Positive Integer householdSize
) {
}