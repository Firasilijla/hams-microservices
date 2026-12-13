package com.hams.distribution.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "distributions")
public class Distribution {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "distribution_code", nullable = false, unique = true, length = 30)
    private String distributionCode;

    @Column(name = "beneficiary_id", nullable = false)
    private Long beneficiaryId;

    @Column(name = "program_id", nullable = false)
    private Long programId;

    @Column(name = "assistance_type", nullable = false, length = 100)
    private String assistanceType;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal quantity;

    @Column(length = 50)
    private String unit;

    @Column(name = "distribution_date", nullable = false)
    private LocalDate distributionDate;

    @Column(nullable = false, length = 30)
    private String status = "PENDING";

    protected Distribution() {
    }

    public Distribution(String distributionCode, Long beneficiaryId, Long programId,
                        String assistanceType, BigDecimal quantity, String unit,
                        LocalDate distributionDate) {
        this.distributionCode = distributionCode;
        this.beneficiaryId = beneficiaryId;
        this.programId = programId;
        this.assistanceType = assistanceType;
        this.quantity = quantity;
        this.unit = unit;
        this.distributionDate = distributionDate;
    }

    public Long getId() {
        return id;
    }

    public String getDistributionCode() {
        return distributionCode;
    }

    public Long getBeneficiaryId() {
        return beneficiaryId;
    }

    public Long getProgramId() {
        return programId;
    }

    public String getAssistanceType() {
        return assistanceType;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public LocalDate getDistributionDate() {
        return distributionDate;
    }

    public String getStatus() {
        return status;
    }
}