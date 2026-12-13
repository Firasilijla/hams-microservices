
/**
 *
 * @author فراس
 */

package com.hams.beneficiary.repository;

import com.hams.beneficiary.model.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
}