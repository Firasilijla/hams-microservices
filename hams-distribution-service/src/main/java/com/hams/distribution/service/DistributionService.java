package com.hams.distribution.service;

import com.hams.distribution.client.BeneficiaryClient;
import com.hams.distribution.model.Distribution;
import com.hams.distribution.repository.DistributionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

@Service
public class DistributionService {

    private final DistributionRepository repository;
    private final BeneficiaryClient beneficiaryClient;

    public DistributionService(DistributionRepository repository,
                               BeneficiaryClient beneficiaryClient) {
        this.repository = repository;
        this.beneficiaryClient = beneficiaryClient;
    }

    public Distribution create(String distributionCode, Long beneficiaryId,
                               Long programId, String assistanceType,
                               BigDecimal quantity, String unit,
                               LocalDate distributionDate) {
        boolean beneficiaryExists;
        try {
            beneficiaryExists = beneficiaryClient.exists(beneficiaryId);
        } catch (RestClientException exception) {
            throw new BeneficiaryServiceUnavailableException(exception);
        }

        if (!beneficiaryExists) {
            throw new BeneficiaryNotFoundException(beneficiaryId);
        }

        Distribution distribution = new Distribution(
                distributionCode, beneficiaryId, programId,
                assistanceType, quantity, unit, distributionDate
        );

        return repository.save(distribution);
    }

    public Optional<Distribution> findById(Long id) {
        return repository.findById(id);
    }

    public static class BeneficiaryNotFoundException extends RuntimeException {

        public BeneficiaryNotFoundException(Long beneficiaryId) {
            super("Beneficiary " + beneficiaryId + " was not found.");
        }
    }

    public static class BeneficiaryServiceUnavailableException extends RuntimeException {

        public BeneficiaryServiceUnavailableException(Throwable cause) {
            super("Could not verify the beneficiary with Beneficiary Service.", cause);
        }
    }
}