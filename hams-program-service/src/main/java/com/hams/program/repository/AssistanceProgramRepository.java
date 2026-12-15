package com.hams.program.repository;

import com.hams.program.model.AssistanceProgram;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AssistanceProgramRepository
        extends JpaRepository<AssistanceProgram, Long> {

    Optional<AssistanceProgram> findByIdAndArchivedFalse(Long id);

    boolean existsByProgramCode(String programCode);

    @Query("""
        select p from AssistanceProgram p where p.archived = false
        and (lower(p.programCode) like :pattern escape '!'
             or lower(p.programName) like :pattern escape '!')
        """)
    Page<AssistanceProgram> search(@Param("pattern") String pattern, Pageable pageable);

    @Query(value = "select * from assistance_programs where id = :id and archived = false for update",
           nativeQuery = true)
    Optional<AssistanceProgram> lockVisible(@Param("id") Long id);
}
