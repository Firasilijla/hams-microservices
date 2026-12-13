package com.hams.beneficiary.controller;

import com.hams.beneficiary.model.Beneficiary;
import com.hams.beneficiary.service.BeneficiaryService;
import com.hams.beneficiary.view.BeneficiaryResponse;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryController {

    private final BeneficiaryService service;

    public BeneficiaryController(BeneficiaryService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<BeneficiaryResponse> create(
            @Valid @RequestBody CreateBeneficiaryRequest request) {
        Beneficiary saved = service.create(
                request.beneficiaryCode(),
                request.fullName(),
                request.address(),
                request.householdSize()
        );

        URI location = URI.create("/api/beneficiaries/" + saved.getId());
        return ResponseEntity.created(location)
                .body(BeneficiaryResponse.from(saved));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BeneficiaryResponse> findById(@PathVariable Long id) {
        return ResponseEntity.of(service.findById(id).map(BeneficiaryResponse::from));
    }
}