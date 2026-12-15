package com.hams.reporting;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class ReportController {
    private final RestClient distributions;

    public ReportController(@LoadBalanced RestClient.Builder builder,
            @Value("${HAMS_REPORTING_SERVICE_TOKEN:}") String serviceToken) {
        distributions = builder.clone().baseUrl("http://hams-distribution-service")
                .defaultHeader("X-Hams-Service-Token", serviceToken).build();
    }

    @GetMapping("/api/reports/summary")
    public Summary summary(@RequestParam LocalDate from, @RequestParam LocalDate to,
            @RequestParam(required = false) Long programId) {
        if (from.isAfter(to) || (programId != null && programId < 1)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Check the dates and program ID.");
        }
        try {
            var counts = distributions.get().uri(uri -> uri.path("/api/distributions/report-counts")
                    .queryParam("from", from).queryParam("to", to)
                    .queryParamIfPresent("programId", Optional.ofNullable(programId)).build())
                    .retrieve().body(Counts.class);
            if (counts == null) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Distribution counts are unavailable.");
            }
            return new Summary(from, to, programId, counts);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Distribution counts are unavailable.", exception);
        }
    }

    public record Summary(LocalDate from, LocalDate to, Long programId, Counts counts) {}
    public record Counts(long beneficiaries, long beneficiariesServed, long distributions,
                         long completed, long pending, long unsuccessful) {}
}
