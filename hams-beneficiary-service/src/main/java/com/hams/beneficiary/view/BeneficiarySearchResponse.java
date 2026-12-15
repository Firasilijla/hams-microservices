package com.hams.beneficiary.view;

import com.hams.beneficiary.model.Beneficiary;
import java.util.List;
import org.springframework.data.domain.Page;

public record BeneficiarySearchResponse(
        List<BeneficiaryResponse> items,
        int page,
        int size,
        long totalElements
) {
    public static BeneficiarySearchResponse from(Page<Beneficiary> results) {
        return new BeneficiarySearchResponse(
                results.map(BeneficiaryResponse::from).getContent(),
                results.getNumber(),
                results.getSize(),
                results.getTotalElements()
        );
    }
}
