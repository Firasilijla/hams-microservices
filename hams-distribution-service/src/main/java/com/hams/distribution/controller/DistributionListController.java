package com.hams.distribution.controller;

import com.hams.distribution.service.DistributionListService;
import com.hams.distribution.service.DistributionListService.Summary;
import com.hams.distribution.service.DistributionListService.Detail;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/distributions/lists")
public class DistributionListController {
    private final DistributionListService service;

    public DistributionListController(DistributionListService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Detail create(@Valid @RequestBody CreateList request) {
        return service.create(request.listCode().trim(), request.listName().trim(), request.programId(),
                request.plannedDate(), request.location(), request.beneficiaryIds());
    }

    @GetMapping
    public List<Summary> recent() {
        return service.recent();
    }

    @GetMapping("/{id}")
    public Detail find(@PathVariable long id) {
        return service.find(id);
    }

    @PutMapping("/{id}/eligibility/{beneficiaryId}")
    public Detail review(@PathVariable long id, @PathVariable long beneficiaryId,
            @Valid @RequestBody Review request) {
        return service.review(id, beneficiaryId, request.status(), request.notes());
    }

    @PostMapping("/{id}/approve")
    public Detail approve(@PathVariable long id) {
        return service.approve(id);
    }

    @PostMapping("/{id}/deliveries/{beneficiaryId}")
    public Detail deliver(@PathVariable long id, @PathVariable long beneficiaryId,
            @Valid @RequestBody Delivery request) {
        return service.deliver(id, beneficiaryId, request.quantity(), request.unit(), request.date());
    }

    public record Delivery(@NotNull @DecimalMin("0.01") @Digits(integer = 8, fraction = 2) BigDecimal quantity,
                           @Size(max = 50) String unit, @NotNull LocalDate date) {}

    public record Review(@NotNull @Pattern(regexp = "ELIGIBLE|INELIGIBLE") String status,
                         @Size(max = 500) String notes) {}

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail listError(ResponseStatusException exception) {
        return exception.getBody();
    }

    public record CreateList(@NotBlank @Size(max = 30) String listCode,
                             @NotBlank @Size(max = 150) String listName,
                             @NotNull @Positive Long programId,
                             @NotNull LocalDate plannedDate,
                             @Size(max = 255) String location,
                             @NotNull @Size(min = 1, max = 50) List<@NotNull @Positive Long> beneficiaryIds) {}
}
