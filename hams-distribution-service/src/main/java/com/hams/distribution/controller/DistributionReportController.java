package com.hams.distribution.controller;

import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class DistributionReportController {
    private static final String COUNTS_QUERY = """
            select count(distinct beneficiary_id) as beneficiaries,
                   count(distinct case when status = 'COMPLETED' then beneficiary_id end) as served,
                   count(*) as distributions,
                   count(case when status = 'COMPLETED' then 1 end) as completed,
                   count(case when status = 'PENDING' then 1 end) as pending,
                   count(case when status = 'UNSUCCESSFUL' then 1 end) as unsuccessful
            from distributions
            where distribution_date >= ? and distribution_date <= ?
            """;
    private final JdbcTemplate jdbc;

    public DistributionReportController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/distributions/report-counts")
    public Counts counts(@RequestParam LocalDate from, @RequestParam LocalDate to,
                         @RequestParam(required = false) Long programId) {
        if (from.isAfter(to) || (programId != null && programId < 1)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Check the dates and program ID.");
        }
        String sql = programId == null ? COUNTS_QUERY : COUNTS_QUERY + " and program_id = ?";
        Object[] parameters = programId == null ? new Object[] { from, to } : new Object[] { from, to, programId };
        return jdbc.queryForObject(sql, (row, index) -> new Counts(
                row.getLong("beneficiaries"), row.getLong("served"), row.getLong("distributions"),
                row.getLong("completed"), row.getLong("pending"), row.getLong("unsuccessful")), parameters);
    }

    public record Counts(long beneficiaries, long beneficiariesServed, long distributions,
                         long completed, long pending, long unsuccessful) {}
}
