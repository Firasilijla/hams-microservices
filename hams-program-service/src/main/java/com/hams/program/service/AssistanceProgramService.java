package com.hams.program.service;

import com.hams.program.model.AssistanceProgram;
import com.hams.program.model.ProgramStatus;
import com.hams.program.repository.AssistanceProgramRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AssistanceProgramService {

    private final AssistanceProgramRepository repository;

    public AssistanceProgramService(AssistanceProgramRepository repository) {
        this.repository = repository;
    }

    public Optional<AssistanceProgram> findById(Long id) {
        return repository.findByIdAndArchivedFalse(id);
    }

    public Page<AssistanceProgram> search(String query, Pageable pageable) {
        String literal = query.strip().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return repository.search("%" + literal + "%", pageable);
    }

    public AssistanceProgram create(String code, String name, String type, String description,
                                    String eligibility, LocalDate start, LocalDate end, BigDecimal budget) {
        checkDates(start, end);
        String normalizedCode = code.strip();
        try {
            return repository.saveAndFlush(new AssistanceProgram(normalizedCode, name.strip(),
                    type.strip(), description, eligibility, start, end, budget));
        } catch (DataIntegrityViolationException exception) {
            if (repository.existsByProgramCode(normalizedCode)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Program code already exists.");
            }
            throw exception;
        }
    }

    @Transactional
    public Optional<AssistanceProgram> update(long id, String name, String type, String description,
                    String eligibility, LocalDate start, LocalDate end, BigDecimal budget, ProgramStatus status) {
        checkDates(start, end);
        return repository.lockVisible(id).map(program -> {
            program.updateDetails(name.strip(), type.strip(), description, eligibility, start, end, budget, status);
            return program;
        });
    }

    @Transactional
    public boolean archive(long id) {
        Optional<AssistanceProgram> program = repository.lockVisible(id);
        program.ifPresent(AssistanceProgram::archive);
        return program.isPresent();
    }

    private void checkDates(LocalDate start, LocalDate end) {
        if (end != null && end.isBefore(start)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date must not precede start date.");
        }
    }
}
