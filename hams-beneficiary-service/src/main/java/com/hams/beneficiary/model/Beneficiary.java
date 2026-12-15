package com.hams.beneficiary.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "beneficiaries")
public class Beneficiary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "beneficiary_code", nullable = false, unique = true, length = 30)
    private String beneficiaryCode;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(length = 20, insertable = false, updatable = false)
    private String phone;

    @Column(name = "household_size", nullable = false)
    private int householdSize;

    @Column(name = "registration_status", nullable = false, length = 30)
    private String registrationStatus = "ACTIVE";

    protected Beneficiary() {
    }

    public Beneficiary(String beneficiaryCode, String fullName,
                       String address, int householdSize) {
        this.beneficiaryCode = beneficiaryCode;
        this.fullName = fullName;
        this.address = address;
        this.householdSize = householdSize;
    }

    public void updateDetails(String fullName, String address, int householdSize) {
        this.fullName = fullName;
        this.address = address;
        this.householdSize = householdSize;
    }

    public void archive() {
        registrationStatus = "INACTIVE";
    }

    public Long getId() {
        return id;
    }

    public String getBeneficiaryCode() {
        return beneficiaryCode;
    }

    public String getFullName() {
        return fullName;
    }

    public String getAddress() {
        return address;
    }

    public int getHouseholdSize() {
        return householdSize;
    }

    public String getRegistrationStatus() {
        return registrationStatus;
    }
}
