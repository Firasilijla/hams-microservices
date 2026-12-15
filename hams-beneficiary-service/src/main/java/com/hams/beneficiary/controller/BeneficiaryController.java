package com.hams.beneficiary.controller;

import com.hams.beneficiary.model.Beneficiary;
import com.hams.beneficiary.service.BeneficiaryService;
import com.hams.beneficiary.view.BeneficiaryResponse;
import com.hams.beneficiary.view.BeneficiarySearchResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.net.URI;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    @GetMapping
    public BeneficiarySearchResponse search(
            @RequestParam(defaultValue = "") @Size(max = 150) String query,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return BeneficiarySearchResponse.from(service.search(
                query, PageRequest.of(page, size, Sort.by("id"))
        ));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BeneficiaryResponse> update(
            @PathVariable Long id, @Valid @RequestBody UpdateBeneficiaryRequest request) {
        return ResponseEntity.of(service.update(
                id, request.fullName(), request.address(), request.householdSize()
        ).map(BeneficiaryResponse::from));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> archive(@PathVariable Long id) {
        return service.archive(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }
}
