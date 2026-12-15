package com.hams.identity.controller;

import java.time.LocalDate;
import java.security.Principal;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/api/staff/reports")
public class StaffReportController {
    private final RestClient reports;
    private final StaffProgramController programs;

    public StaffReportController(StaffProgramController programs,
            @Value("${HAMS_REPORTING_BASE_URL:http://localhost:8085}") String url,
            @Value("${HAMS_REPORTING_SERVICE_TOKEN:}") String token) {
        this.programs = programs;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(8000);
        reports = RestClient.builder().baseUrl(url).requestFactory(factory)
                .defaultHeader("X-Hams-Service-Token", token).build();
    }

    @GetMapping("/programs")
    public ResponseEntity<byte[]> programs(@RequestParam(defaultValue = "") String query,
                                           @RequestParam(defaultValue = "0") int page) {
        return programs.search(query, page);
    }

    @GetMapping("/summary")
    public ResponseEntity<byte[]> summary(@RequestParam LocalDate from, @RequestParam LocalDate to,
                                         @RequestParam(required = false) Long programId) {
        return forward(reports.get().uri(uri -> uri.path("/api/reports/summary")
                .queryParam("from", from).queryParam("to", to)
                .queryParamIfPresent("programId", Optional.ofNullable(programId)).build()));
    }

    @GetMapping("/quality")
    public ResponseEntity<byte[]> issues(@RequestParam(required = false) String status,
                                        @RequestParam(defaultValue = "0") int page) {
        return forward(reports.get().uri(uri -> uri.path("/api/reports/quality").queryParam("page", page)
                .queryParamIfPresent("status", Optional.ofNullable(status)).build()));
    }

    @PostMapping("/quality/scan")
    public ResponseEntity<byte[]> scan(@RequestParam LocalDate from, @RequestParam LocalDate to,
                                      @RequestParam(required = false) Long programId) {
        return forward(reports.post().uri(uri -> uri.path("/api/reports/quality/scan")
                .queryParam("from", from).queryParam("to", to)
                .queryParamIfPresent("programId", Optional.ofNullable(programId)).build()));
    }

    @PutMapping("/quality/{id}")
    public ResponseEntity<byte[]> review(@PathVariable long id, @RequestBody Review request, Principal principal) {
        return forward(reports.put().uri("/api/reports/quality/{id}", id).contentType(MediaType.APPLICATION_JSON)
                .body(new StaffReview(request.status(), request.notes(), principal.getName())));
    }

    public record Review(String status, String notes) {}
    private record StaffReview(String status, String notes, String reviewer) {}

    private ResponseEntity<byte[]> forward(RestClient.RequestHeadersSpec<?> request) {
        try {
            return request.exchange((outbound, response) -> {
                        int status = response.getStatusCode().value();
                        if (status == 204) return ResponseEntity.noContent().build();
                        if (status == 401 || status == 403) return ResponseEntity.status(503).build();
                        return ResponseEntity.status(status).contentType(
                                status >= 400 ? MediaType.APPLICATION_PROBLEM_JSON : MediaType.APPLICATION_JSON)
                                .body(response.getBody().readAllBytes());
                    });
        } catch (ResourceAccessException exception) {
            return ResponseEntity.status(503).build();
        }
    }
}
