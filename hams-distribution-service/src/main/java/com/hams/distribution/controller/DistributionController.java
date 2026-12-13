package com.hams.distribution.controller;

import com.hams.distribution.model.Distribution;
import com.hams.distribution.service.DistributionService;
import com.hams.distribution.service.DistributionService.BeneficiaryNotFoundException;
import com.hams.distribution.service.DistributionService.BeneficiaryServiceUnavailableException;
import com.hams.distribution.view.DistributionResponse;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/distributions")
public class DistributionController {

    private final DistributionService service;

    public DistributionController(DistributionService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<DistributionResponse> create(
            @Valid @RequestBody CreateDistributionRequest request) {
        Distribution saved = service.create(
                request.distributionCode(),
                request.beneficiaryId(),
                request.programId(),
                request.assistanceType(),
                request.quantity(),
                request.unit(),
                request.distributionDate()
        );

        URI location = URI.create("/api/distributions/" + saved.getId());
        return ResponseEntity.created(location)
                .body(DistributionResponse.from(saved));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DistributionResponse> findById(@PathVariable Long id) {
        return ResponseEntity.of(service.findById(id).map(DistributionResponse::from));
    }

    @ExceptionHandler(BeneficiaryNotFoundException.class)
    public ProblemDetail beneficiaryNotFound(BeneficiaryNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, exception.getMessage()
        );
    }

    @ExceptionHandler(BeneficiaryServiceUnavailableException.class)
    public ProblemDetail beneficiaryServiceUnavailable(
            BeneficiaryServiceUnavailableException exception) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage()
        );
    }
}