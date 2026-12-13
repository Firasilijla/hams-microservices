package com.hams.beneficiary.view;

import com.hams.beneficiary.model.Beneficiary;

public record BeneficiaryResponse(
        Long id,
        String beneficiaryCode,
        String fullName,
        String address,
        int householdSize,
        String registrationStatus
) {
    public static BeneficiaryResponse from(Beneficiary beneficiary) {
        return new BeneficiaryResponse(
                beneficiary.getId(),
                beneficiary.getBeneficiaryCode(),
                beneficiary.getFullName(),
                beneficiary.getAddress(),
                beneficiary.getHouseholdSize(),
                beneficiary.getRegistrationStatus()
        );
    }
}