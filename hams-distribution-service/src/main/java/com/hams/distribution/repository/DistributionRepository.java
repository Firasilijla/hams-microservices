package com.hams.distribution.repository;

import com.hams.distribution.model.Distribution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DistributionRepository extends JpaRepository<Distribution, Long> {
    Page<Distribution> findByBeneficiaryId(Long beneficiaryId, Pageable pageable);

    boolean existsByDistributionCode(String distributionCode);

    @Modifying(clearAutomatically = true)
    @Query("update Distribution d set d.status = :status where d.id = :id")
    void updateStatus(@Param("id") Long id, @Param("status") String status);
}
