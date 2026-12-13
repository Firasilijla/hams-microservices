package com.hams.distribution.view;

import com.hams.distribution.model.Distribution;
import java.math.BigDecimal;
import java.time.LocalDate;

public record DistributionResponse(
        Long id,
        String distributionCode,
        Long beneficiaryId,
        Long programId,
        String assistanceType,
        BigDecimal quantity,
        String unit,
        LocalDate distributionDate,
        String status
) {
    public static DistributionResponse from(Distribution distribution) {
        return new DistributionResponse(
                distribution.getId(),
                distribution.getDistributionCode(),
                distribution.getBeneficiaryId(),
                distribution.getProgramId(),
                distribution.getAssistanceType(),
                distribution.getQuantity(),
                distribution.getUnit(),
                distribution.getDistributionDate(),
                distribution.getStatus()
        );
    }
}