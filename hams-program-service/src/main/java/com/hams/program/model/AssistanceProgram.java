package com.hams.program.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "assistance_programs")
public class AssistanceProgram {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "program_code", nullable = false, unique = true, length = 30)
    private String programCode;

    @Column(name = "program_name", nullable = false, length = 150)
    private String programName;

    @Column(name = "assistance_type", nullable = false, length = 100)
    private String assistanceType;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "eligibility_criteria", columnDefinition = "TEXT")
    private String eligibilityCriteria;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(precision = 14, scale = 2)
    private BigDecimal budget;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProgramStatus status = ProgramStatus.PLANNED;

    @Column(nullable = false)
    private boolean archived;

    protected AssistanceProgram() {
    }

    public AssistanceProgram(String code, String name, String type, String description,
                             String eligibility, LocalDate start, LocalDate end, BigDecimal budget) {
        this.programCode = code;
        updateDetails(name, type, description, eligibility, start, end, budget, ProgramStatus.PLANNED);
    }

    public void updateDetails(String name, String type, String description, String eligibility,
                              LocalDate start, LocalDate end, BigDecimal budget, ProgramStatus status) {
        this.programName = name;
        this.assistanceType = type;
        this.description = description;
        this.eligibilityCriteria = eligibility;
        this.startDate = start;
        this.endDate = end;
        this.budget = budget;
        this.status = status;
    }

    public void archive() {
        archived = true;
    }

    public Long getId() {
        return id;
    }

    public String getProgramCode() {
        return programCode;
    }

    public String getProgramName() {
        return programName;
    }

    public String getAssistanceType() {
        return assistanceType;
    }

    public String getDescription() {
        return description;
    }

    public String getEligibilityCriteria() {
        return eligibilityCriteria;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public BigDecimal getBudget() {
        return budget;
    }

    public ProgramStatus getStatus() {
        return status;
    }
}
