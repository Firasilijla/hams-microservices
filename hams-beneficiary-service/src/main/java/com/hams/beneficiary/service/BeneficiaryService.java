package com.hams.beneficiary.service;

import com.hams.beneficiary.model.Beneficiary;
import com.hams.beneficiary.repository.BeneficiaryRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class BeneficiaryService {

    private final BeneficiaryRepository repository;

    public BeneficiaryService(BeneficiaryRepository repository) {
        this.repository = repository;
    }

    public Beneficiary create(String beneficiaryCode, String fullName,
                              String address, int householdSize) {
        Beneficiary beneficiary = new Beneficiary(
                beneficiaryCode, fullName, address, householdSize
        );
        return repository.save(beneficiary);
    }

    public Optional<Beneficiary> findById(Long id) {
        return repository.findById(id);
    }
}