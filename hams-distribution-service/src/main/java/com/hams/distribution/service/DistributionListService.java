package com.hams.distribution.service;

import com.hams.distribution.client.BeneficiaryClient;
import com.hams.distribution.client.ProgramClient;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DistributionListService {
    private static final String SELECT_LIST = """
            select id, list_code, list_name, program_id, planned_date, distribution_location, status
            from distribution_lists
            """;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final ProgramClient programs;
    private final BeneficiaryClient beneficiaries;

    public DistributionListService(JdbcTemplate jdbc, TransactionTemplate transaction,
            ProgramClient programs, BeneficiaryClient beneficiaries) {
        this.jdbc = jdbc;
        this.transaction = transaction;
        this.programs = programs;
        this.beneficiaries = beneficiaries;
    }

    public Detail create(String code, String name, long programId, LocalDate date,
            String location, List<Long> beneficiaryIds) {
        if (new HashSet<>(beneficiaryIds).size() != beneficiaryIds.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A beneficiary appears more than once.");
        }

        programs.assistanceType(programId);
        try {
            for (long id : beneficiaryIds) {
                if (!beneficiaries.exists(id)) {
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Beneficiary " + id + " was not found.");
                }
            }
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not verify beneficiaries.", exception);
        }

        try {
            return transaction.execute(status -> {
                var key = new GeneratedKeyHolder();
                jdbc.update(connection -> {
                    var statement = connection.prepareStatement("""
                            insert into distribution_lists
                            (list_code, list_name, program_id, planned_date, distribution_location)
                            values (?, ?, ?, ?, ?)
                            """, Statement.RETURN_GENERATED_KEYS);
                    statement.setString(1, code);
                    statement.setString(2, name);
                    statement.setLong(3, programId);
                    statement.setObject(4, date);
                    statement.setString(5, location);
                    return statement;
                }, key);
                long id = key.getKey().longValue();
                jdbc.batchUpdate("""
                        insert into distribution_list_items (distribution_list_id, beneficiary_id)
                        values (?, ?)
                        """, beneficiaryIds, beneficiaryIds.size(), (statement, beneficiaryId) -> {
                    statement.setLong(1, id);
                    statement.setLong(2, beneficiaryId);
                });
                return find(id);
            });
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This list code is already in use.", exception);
        }
    }

    public List<Summary> recent() {
        return jdbc.query(SELECT_LIST + " order by id desc limit 20", this::mapSummary);
    }

    @Transactional
    public Detail review(long id, long beneficiaryId, String status, String notes) {
        lockReviewableList(id);
        Detail current = find(id);
        if (current.members().stream().noneMatch(member -> member.beneficiaryId() == beneficiaryId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This beneficiary is not in the list.");
        }
        jdbc.update("""
                update distribution_list_items set eligibility_status = ?, review_notes = ?
                where distribution_list_id = ? and beneficiary_id = ?
                """, status, notes, id, beneficiaryId);
        jdbc.update("update distribution_lists set status = 'UNDER_REVIEW' where id = ?", id);
        return find(id);
    }

    @Transactional
    public Detail approve(long id) {
        lockReviewableList(id);
        var members = find(id).members();
        if (members.isEmpty() || members.stream().anyMatch(member -> "PENDING".equals(member.eligibilityStatus()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Review every beneficiary before approving this list.");
        }
        jdbc.update("update distribution_lists set status = 'APPROVED' where id = ?", id);
        return find(id);
    }

    private void lockReviewableList(long id) {
        String status = list(id, true).status();
        if (!"DRAFT".equals(status) && !"UNDER_REVIEW".equals(status)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This list is closed for eligibility review.");
        }
    }

    public Detail deliver(long id, long beneficiaryId, BigDecimal quantity, String unit, LocalDate date) {
        var planned = list(id, false);
        requireApproved(planned);
        String assistanceType = programs.assistanceType(planned.programId());
        return transaction.execute(transactionStatus -> {
            var approved = list(id, true);
            requireApproved(approved);
            long itemId = jdbc.query("""
                    select id, eligibility_status from distribution_list_items
                    where distribution_list_id = ? and beneficiary_id = ?
                    """, (row, index) -> {
                        if (!"ELIGIBLE".equals(row.getString("eligibility_status"))) {
                            throw new ResponseStatusException(HttpStatus.CONFLICT, "This beneficiary is not eligible.");
                        }
                        return row.getLong("id");
                    }, id, beneficiaryId).stream().findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "This beneficiary is not in the list."));
            var previous = jdbc.query("""
                    select id, status from distributions where distribution_list_item_id = ?
                    order by id desc limit 1 for update
                    """, (row, index) -> new ExistingDelivery(row.getLong("id"), row.getString("status")), itemId)
                    .stream().findFirst();
            if (previous.isPresent()) {
                var delivery = previous.get();
                if (!"PENDING".equals(delivery.status())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "A delivery outcome is already recorded.");
                }
                jdbc.update("""
                        update distributions set quantity = ?, unit = ?, distribution_date = ?, status = 'COMPLETED'
                        where id = ?
                        """, quantity, unit, date, delivery.id());
            } else {
                String code = "LD-" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
                jdbc.update("""
                        insert into distributions (distribution_code, distribution_list_item_id, beneficiary_id,
                            program_id, assistance_type, quantity, unit, distribution_date, status)
                        values (?, ?, ?, ?, ?, ?, ?, ?, 'COMPLETED')
                        """, code, itemId, beneficiaryId, approved.programId(), assistanceType, quantity, unit, date);
            }
            return find(id);
        });
    }

    private void requireApproved(Summary list) {
        if (!"APPROVED".equals(list.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Approve this list before recording a delivery.");
        }
    }

    private Summary list(long id, boolean lock) {
        return jdbc.query(SELECT_LIST + " where id = ?" + (lock ? " for update" : ""), this::mapSummary, id)
                .stream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Distribution list was not found."));
    }

    public Detail find(long id) {
        var summary = list(id, false);
        var items = jdbc.query("""
                select item.beneficiary_id, item.eligibility_status, item.review_notes,
                    delivery.distribution_code, delivery.status as delivery_status
                from distribution_list_items item
                left join distributions delivery on delivery.id = (
                    select max(record.id) from distributions record where record.distribution_list_item_id = item.id
                )
                where item.distribution_list_id = ? order by item.id
                """, (row, index) -> new Member(row.getLong("beneficiary_id"), row.getString("eligibility_status"),
                        row.getString("review_notes"), row.getString("distribution_code"),
                        row.getString("delivery_status")), id);
        return new Detail(summary, items);
    }

    private Summary mapSummary(ResultSet row, int index) throws SQLException {
        return new Summary(row.getLong("id"), row.getString("list_code"), row.getString("list_name"),
                row.getLong("program_id"), row.getObject("planned_date", LocalDate.class),
                row.getString("distribution_location"), row.getString("status"));
    }

    public record Summary(long id, String listCode, String listName, long programId,
                          LocalDate plannedDate, String location, String status) {}

    public record Member(long beneficiaryId, String eligibilityStatus, String reviewNotes,
                         String deliveryCode, String deliveryStatus) {}

    private record ExistingDelivery(long id, String status) {}

    public record Detail(Summary list, List<Member> members) {}
}
