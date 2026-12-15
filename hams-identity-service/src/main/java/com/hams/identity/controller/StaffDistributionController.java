package com.hams.identity.controller;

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
@RequestMapping("/api/staff/distributions")
public class StaffDistributionController {

    private static final String PATH = "/api/distributions";
    private final RestClient client;

    public StaffDistributionController(
            @Value("${hams.distribution.base-url:http://localhost:8082}") String url,
            @Value("${hams.distribution.staff-token:}") String token) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(10000);
        client = RestClient.builder().baseUrl(url).requestFactory(factory)
                .defaultHeader("X-Hams-Service-Token", token).build();
    }

    @PostMapping
    public ResponseEntity<byte[]> create(@RequestBody String body) {
        return forward(client.post().uri(PATH).contentType(MediaType.APPLICATION_JSON).body(body));
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> find(@PathVariable long id) {
        return forward(client.get().uri(PATH + "/{id}", id));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<byte[]> updateStatus(@PathVariable long id, @RequestBody String body) {
        return forward(client.put().uri(PATH + "/{id}/status", id)
                .contentType(MediaType.APPLICATION_JSON).body(body));
    }

    @GetMapping
    public ResponseEntity<byte[]> history(@RequestParam long beneficiaryId,
                                          @RequestParam(defaultValue = "0") int page) {
        return forward(client.get().uri(PATH + "?beneficiaryId={id}&page={page}", beneficiaryId, page));
    }

    private ResponseEntity<byte[]> forward(RestClient.RequestHeadersSpec<?> request) {
        try {
            return request.exchange((outbound, response) -> {
                int status = response.getStatusCode().value();
                if (status == 401 || status == 403 || status >= 500) {
                    return ResponseEntity.status(503).build();
                }
                var result = ResponseEntity.status(status);
                var location = response.getHeaders().getLocation();
                if (status == 201 && location != null && location.getPath().startsWith(PATH + "/")) {
                    result.header("Location", "/api/staff/distributions/" + location.getPath().substring(PATH.length() + 1));
                }
                return result.contentType(MediaType.APPLICATION_JSON).body(response.getBody().readAllBytes());
            });
        } catch (ResourceAccessException exception) {
            return ResponseEntity.status(503).build();
        }
    }

    @PostMapping("/lists")
    public ResponseEntity<byte[]> createList(@RequestBody String body) {
        return forward(client.post().uri(PATH + "/lists").contentType(MediaType.APPLICATION_JSON).body(body));
    }

    @GetMapping("/lists")
    public ResponseEntity<byte[]> recentLists() {
        return forward(client.get().uri(PATH + "/lists"));
    }

    @GetMapping("/lists/{id}")
    public ResponseEntity<byte[]> findList(@PathVariable long id) {
        return forward(client.get().uri(PATH + "/lists/{id}", id));
    }

    @PutMapping("/lists/{id}/eligibility/{beneficiaryId}")
    public ResponseEntity<byte[]> reviewEligibility(@PathVariable long id, @PathVariable long beneficiaryId,
            @RequestBody String body) {
        return forward(client.put().uri(PATH + "/lists/{id}/eligibility/{beneficiaryId}", id, beneficiaryId)
                .contentType(MediaType.APPLICATION_JSON).body(body));
    }

    @PostMapping("/lists/{id}/approve")
    public ResponseEntity<byte[]> approveList(@PathVariable long id) {
        return forward(client.post().uri(PATH + "/lists/{id}/approve", id));
    }

    @PostMapping("/lists/{id}/deliveries/{beneficiaryId}")
    public ResponseEntity<byte[]> recordDelivery(@PathVariable long id, @PathVariable long beneficiaryId,
            @RequestBody String body) {
        return forward(client.post().uri(PATH + "/lists/{id}/deliveries/{beneficiaryId}", id, beneficiaryId)
                .contentType(MediaType.APPLICATION_JSON).body(body));
    }
}
