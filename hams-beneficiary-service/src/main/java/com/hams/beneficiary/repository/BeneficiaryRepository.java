
/**
 *
 * @author فراس
 */

package com.hams.beneficiary.repository;

import com.hams.beneficiary.model.Beneficiary;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {

    Optional<Beneficiary> findByIdAndRegistrationStatusNot(Long id, String excludedStatus);

    @Query("""
            select b from Beneficiary b
            where b.registrationStatus <> 'INACTIVE'
              and (lower(b.fullName) like :pattern escape '!'
                   or lower(b.beneficiaryCode) like :pattern escape '!'
                   or b.phone like :pattern escape '!')
            """)
    Page<Beneficiary> searchVisible(@Param("pattern") String pattern, Pageable pageable);

    @Query(value = "select * from beneficiaries where id = :id and registration_status <> 'INACTIVE' for update",
            nativeQuery = true)
    Optional<Beneficiary> lockVisible(@Param("id") Long id);
}
