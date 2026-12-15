package com.hams.distribution.service;

import com.hams.distribution.client.BeneficiaryClient;
import com.hams.distribution.client.ProgramClient;
import com.hams.distribution.model.Distribution;
import com.hams.distribution.repository.DistributionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DistributionService {

    @org.springframework.transaction.annotation.Transactional
    public Optional<Distribution> updateStatus(Long id, String status) {
        repository.updateStatus(id, status);
        return repository.findById(id);
    }

    private final DistributionRepository repository;
    private final BeneficiaryClient beneficiaryClient;
    private final ProgramClient programClient;

    public DistributionService(DistributionRepository repository,
                               BeneficiaryClient beneficiaryClient, ProgramClient programClient) {
        this.repository = repository;
        this.beneficiaryClient = beneficiaryClient;
        this.programClient = programClient;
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

        String programType = programClient.assistanceType(programId);
        if (!programType.equalsIgnoreCase(assistanceType.strip())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The assistance type must match the selected program.");
        }

        Distribution distribution = new Distribution(
                distributionCode, beneficiaryId, programId,
                programType, quantity, unit, distributionDate
        );

        try {
            return repository.saveAndFlush(distribution);
        } catch (DataIntegrityViolationException exception) {
            if (repository.existsByDistributionCode(distributionCode)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Distribution code already exists.");
            }
            throw exception;
        }
    }

    public Optional<Distribution> findById(Long id) {
        return repository.findById(id);
    }

    public Page<Distribution> history(Long beneficiaryId, Pageable pageable) {
        return repository.findByBeneficiaryId(beneficiaryId, pageable);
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
