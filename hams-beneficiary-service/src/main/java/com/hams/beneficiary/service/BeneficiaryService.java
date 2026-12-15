package com.hams.beneficiary.service;

import com.hams.beneficiary.model.Beneficiary;
import com.hams.beneficiary.repository.BeneficiaryRepository;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
        return repository.findByIdAndRegistrationStatusNot(id, "INACTIVE");
    }

    public Page<Beneficiary> search(String query, Pageable pageable) {
        String term = query.strip().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return repository.searchVisible("%" + term + "%", pageable);
    }

    @Transactional
    public Optional<Beneficiary> update(Long id, String fullName, String address, int householdSize) {
        return repository.lockVisible(id).map(beneficiary -> {
            beneficiary.updateDetails(fullName, address, householdSize);
            return beneficiary;
        });
    }

    @Transactional
    public boolean archive(Long id) {
        return repository.lockVisible(id).map(beneficiary -> {
            beneficiary.archive();
            return true;
        }).orElse(false);
    }
}
