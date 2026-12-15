package com.hams.program.controller;

import com.hams.program.model.AssistanceProgram;
import com.hams.program.model.ProgramStatus;
import com.hams.program.service.AssistanceProgramService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/programs")
public class AssistanceProgramController {

    private final AssistanceProgramService service;

    public AssistanceProgramController(AssistanceProgramService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProgramResponse> findById(@PathVariable("id") Long id) {
        return ResponseEntity.of(service.findById(id).map(ProgramResponse::from));
    }

    @GetMapping
    public ProgramPage search(@RequestParam(defaultValue = "") @Size(max = 150) String query,
                              @RequestParam(defaultValue = "0") @Min(0) int page) {
        var result = service.search(query, PageRequest.of(page, 20, Sort.by("id")));
        return new ProgramPage(result.map(ProgramResponse::from).getContent(), page, result.getTotalPages(), result.getTotalElements());
    }

    @PostMapping
    public ResponseEntity<ProgramResponse> create(@Valid @RequestBody CreateRequest request) {
        var form = request.details();
        var program = service.create(request.programCode(), form.programName(), form.assistanceType(),
                form.description(), form.eligibilityCriteria(), form.startDate(), form.endDate(), form.budget());
        return ResponseEntity.created(URI.create("/api/programs/" + program.getId()))
                .body(ProgramResponse.from(program));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProgramResponse> update(@PathVariable long id, @Valid @RequestBody UpdateRequest request) {
        var form = request.details();
        return ResponseEntity.of(service.update(id, form.programName(), form.assistanceType(),
                form.description(), form.eligibilityCriteria(), form.startDate(), form.endDate(),
                form.budget(), request.status()).map(ProgramResponse::from));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> archive(@PathVariable long id) {
        return service.archive(id) ? ResponseEntity.noContent().build() : ResponseEntity.notFound().build();
    }

    public record ProgramPage(List<ProgramResponse> items, int page, int totalPages, long totalElements) {}

    public record CreateRequest(@NotBlank @Size(max = 30) String programCode,
                                @NotNull @Valid ProgramDetails details) {}

    public record UpdateRequest(@NotNull @Valid ProgramDetails details, @NotNull ProgramStatus status) {}

    public record ProgramDetails(
            @NotBlank @Size(max = 150) String programName,
            @NotBlank @Size(max = 100) String assistanceType,
            @Size(max = 4000) String description,
            @Size(max = 4000) String eligibilityCriteria,
            @NotNull LocalDate startDate,
            LocalDate endDate,
            @DecimalMin("0") @Digits(integer = 12, fraction = 2) BigDecimal budget) {}

    public record ProgramResponse(
            Long id,
            String programCode,
            String programName,
            String assistanceType,
            String description,
            String eligibilityCriteria,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal budget,
            ProgramStatus status
    ) {
        static ProgramResponse from(AssistanceProgram program) {
            return new ProgramResponse(
                    program.getId(),
                    program.getProgramCode(),
                    program.getProgramName(),
                    program.getAssistanceType(),
                    program.getDescription(),
                    program.getEligibilityCriteria(),
                    program.getStartDate(),
                    program.getEndDate(),
                    program.getBudget(),
                    program.getStatus()
            );
        }
    }
}
