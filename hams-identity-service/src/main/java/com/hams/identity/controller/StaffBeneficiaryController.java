package com.hams.identity.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api/staff/beneficiaries")
public class StaffBeneficiaryController {

    private static final String PATH = "/api/beneficiaries";
    private final RestClient client;

    public StaffBeneficiaryController(
            @Value("${hams.beneficiary.base-url:http://localhost:8081}") String url,
            @Value("${hams.beneficiary.service-token:}") String token) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        client = RestClient.builder().baseUrl(url).requestFactory(factory)
                .defaultHeader("X-Hams-Service-Token", token).build();
    }

    @GetMapping
    public ResponseEntity<byte[]> search(@RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "0") int page) {
        return forward(client.get().uri(PATH + "?query={query}&page={page}", query, page));
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> read(@PathVariable long id) {
        return forward(client.get().uri(PATH + "/{id}", id));
    }

    @PostMapping
    public ResponseEntity<byte[]> create(@RequestBody String request) {
        return forward(client.post().uri(PATH).contentType(MediaType.APPLICATION_JSON).body(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<byte[]> update(@PathVariable long id, @RequestBody String request) {
        return forward(client.put().uri(PATH + "/{id}", id)
                .contentType(MediaType.APPLICATION_JSON).body(request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<byte[]> archive(@PathVariable long id) {
        return forward(client.delete().uri(PATH + "/{id}", id));
    }

    private ResponseEntity<byte[]> forward(RestClient.RequestHeadersSpec<?> request) {
        try {
            return request.exchange((outbound, response) -> {
                int status = response.getStatusCode().value();
                if (status == 204) {
                    return ResponseEntity.noContent().build();
                }
                if (status == 401 || status == 403 || status >= 500) {
                    return ResponseEntity.status(503).build();
                }
                var result = ResponseEntity.status(status);
                var location = response.getHeaders().getLocation();
                if (status == 201 && location != null && location.getPath().startsWith(PATH + "/")) {
                    result.header("Location", "/api/staff" + location.getPath().substring(4));
                }
                return result.contentType(MediaType.APPLICATION_JSON).body(response.getBody().readAllBytes());
            });
        } catch (ResourceAccessException exception) {
            return ResponseEntity.status(503).build();
        }
    }
}
