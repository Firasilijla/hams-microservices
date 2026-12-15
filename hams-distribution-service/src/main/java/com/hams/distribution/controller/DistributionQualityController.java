package com.hams.distribution.controller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class DistributionQualityController {
    private static final String MISSING_DETAILS = "(trim(distribution_code) = '' or trim(assistance_type) = '')";
    private static final String OVERDUE = "(status = 'PENDING' and distribution_date < current_date)";
    private final JdbcTemplate jdbc;

    public DistributionQualityController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/distributions/quality-candidates")
    public List<Candidate> candidates(@RequestParam LocalDate from, @RequestParam LocalDate to,
            @RequestParam(required = false) Long programId, @RequestParam(defaultValue = "0") long after) {
        if (from.isAfter(to) || after < 0 || (programId != null && programId < 1)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Check the scan filters.");
        }
        String sql = "select id, status, " + MISSING_DETAILS + " as incomplete, " + OVERDUE + " as overdue "
                + "from distributions where id > ? and distribution_date between ? and ? "
                + "and (" + MISSING_DETAILS + " or " + OVERDUE + " or status = 'UNSUCCESSFUL') "
                + (programId == null ? "" : "and program_id = ? ") + "order by id limit 100";
        Object[] args = programId == null ? new Object[] { after, from, to } : new Object[] { after, from, to, programId };
        return jdbc.query(sql, rows -> {
            List<Candidate> issues = new ArrayList<>();
            while (rows.next()) {
                long id = rows.getLong("id");
                if (rows.getBoolean("incomplete")) issues.add(new Candidate(id, id, "INCOMPLETE_DISTRIBUTION",
                        "The distribution code or assistance type is blank.", "HIGH"));
                if (rows.getBoolean("overdue")) issues.add(new Candidate(id, id, "PENDING_DISTRIBUTION",
                        "The distribution is still pending after its recorded date.", "LOW"));
                if ("UNSUCCESSFUL".equals(rows.getString("status"))) issues.add(new Candidate(id, id,
                        "UNSUCCESSFUL_DISTRIBUTION", "The distribution was unsuccessful and needs follow-up.", "MEDIUM"));
            }
            return issues;
        }, args);
    }

    public record Candidate(long cursor, long id, String issueType, String description, String severity) {}
}
