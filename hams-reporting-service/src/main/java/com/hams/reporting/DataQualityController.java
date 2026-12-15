package com.hams.reporting;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/reports/quality")
public class DataQualityController {
    private static final int PAGE_SIZE = 20;
    private static final String ISSUES = """
            select id, source_record_id, issue_type, description, severity, status,
                   detected_at, resolved_at, reviewed_by, resolution_notes
            from data_quality_issues where source_service = 'DISTRIBUTION'
            """;
    private final JdbcTemplate jdbc;
    private final RestClient distributions;

    public DataQualityController(JdbcTemplate jdbc, @LoadBalanced RestClient.Builder builder,
            @Value("${HAMS_REPORTING_SERVICE_TOKEN:}") String serviceToken) {
        this.jdbc = jdbc;
        distributions = builder.clone().baseUrl("http://hams-distribution-service")
                .defaultHeader("X-Hams-Service-Token", serviceToken).build();
    }

    @GetMapping
    public Page issues(@RequestParam(required = false) Status status,
                       @RequestParam(defaultValue = "0") int page) {
        if (page < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page number.");
        String sql = ISSUES + (status == null ? "" : " and status = ?") + " order by id desc limit ? offset ?";
        long offset = (long) page * PAGE_SIZE;
        Object[] params = status == null ? new Object[] { PAGE_SIZE + 1, offset }
                : new Object[] { status.name(), PAGE_SIZE + 1, offset };
        var items = jdbc.query(sql, (row, index) -> new Issue(row.getLong("id"), row.getLong("source_record_id"),
                row.getString("issue_type"), row.getString("description"), row.getString("severity"),
                row.getString("status"), row.getObject("detected_at", LocalDateTime.class),
                row.getObject("resolved_at", LocalDateTime.class), row.getString("reviewed_by"),
                row.getString("resolution_notes")), params);
        return new Page(items.stream().limit(PAGE_SIZE).toList(), page, items.size() > PAGE_SIZE);
    }

    @PostMapping("/scan")
    public ScanResult scan(@RequestParam LocalDate from, @RequestParam LocalDate to,
                           @RequestParam(required = false) Long programId) {
        if (from.isAfter(to) || (programId != null && programId < 1)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Check the dates and program ID.");
        }
        long after = 0;
        long matches = 0;
        while (true) {
            Candidate[] batch = scanBatch(from, to, programId, after);
            if (batch.length == 0) return new ScanResult(matches);
            var parameters = Arrays.stream(batch).<Object[]>map(item -> new Object[] {
                    item.id(), item.issueType(), item.description(), item.severity()
            }).toList();
            jdbc.batchUpdate("""
                    insert into data_quality_issues (source_service, source_record_id, issue_type, description, severity)
                    values ('DISTRIBUTION', ?, ?, ?, ?)
                    on duplicate key update id = id
                    """, parameters);
            matches += batch.length;
            after = batch[batch.length - 1].cursor();
        }
    }

    private Candidate[] scanBatch(LocalDate from, LocalDate to, Long programId, long after) {
        try {
            var batch = distributions.get().uri(uri -> uri.path("/api/distributions/quality-candidates")
                    .queryParam("from", from).queryParam("to", to).queryParam("after", after)
                    .queryParamIfPresent("programId", Optional.ofNullable(programId)).build())
                    .retrieve().body(Candidate[].class);
            if (batch != null) return batch;
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not scan distribution records. You can retry the scan.", exception);
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Distribution scan is unavailable.");
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void review(@PathVariable long id, @RequestBody Review request) {
        String notes = request.notes() == null ? null : request.notes().strip();
        if (request.status() == null || request.reviewer() == null || request.reviewer().isBlank()
                || request.reviewer().length() > 100 || (notes != null && notes.length() > 500)
                || (request.status() == Status.RESOLVED && (notes == null || notes.isBlank()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Use a valid status and add a resolution note when resolving an issue.");
        }
        var existing = jdbc.queryForList("""
                select id from data_quality_issues where id = ? and source_service = 'DISTRIBUTION' for update
                """, Long.class, id);
        if (existing.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Issue was not found.");
        jdbc.update("""
                update data_quality_issues set status = ?, resolution_notes = ?, reviewed_by = ?,
                    resolved_at = case when ? = 'RESOLVED' then coalesce(resolved_at, current_timestamp) else null end
                where id = ?
                """, request.status().name(), notes, request.reviewer(), request.status().name(), id);
    }

    public enum Status { OPEN, IN_REVIEW, RESOLVED }
    public record Review(Status status, String notes, String reviewer) {}
    public record Candidate(long cursor, long id, String issueType, String description, String severity) {}
    public record ScanResult(long matches) {}
    public record Page(List<Issue> items, int page, boolean hasNext) {}
    public record Issue(long id, long sourceRecordId, String issueType, String description, String severity,
                        String status, LocalDateTime detectedAt, LocalDateTime resolvedAt,
                        String reviewedBy, String resolutionNotes) {}
}
