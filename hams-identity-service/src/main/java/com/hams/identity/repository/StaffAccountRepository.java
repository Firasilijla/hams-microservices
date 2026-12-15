package com.hams.identity.repository;

import com.hams.identity.model.StaffAccount;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StaffAccountRepository extends JpaRepository<StaffAccount, Long> {

    Optional<StaffAccount> findByUsername(String username);

    @Query(value = "select * from staff_accounts where id = :id or username = :actor order by id for update",
            nativeQuery = true)
    List<StaffAccount> lockForChange(@Param("id") long id, @Param("actor") String actor);
}
