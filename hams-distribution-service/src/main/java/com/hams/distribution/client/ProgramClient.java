package com.hams.distribution.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ProgramClient {
    private final RestClient client;

    public ProgramClient(@LoadBalanced RestClient.Builder builder,
                         @Value("${hams.distribution.service-token:}") String token) {
        client = builder.clone().baseUrl("http://hams-program-service")
                .defaultHeader("X-Hams-Service-Token", token).build();
    }

    public String assistanceType(Long id) {
        try {
            ProgramLookup program = client.get().uri("/api/programs/{id}", id)
                    .retrieve().body(ProgramLookup.class);
            if (program == null || program.assistanceType() == null) {
                throw new IllegalStateException("Program response has no assistance type.");
            }
            return program.assistanceType();
        } catch (HttpClientErrorException.NotFound exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Program " + id + " was not found.");
        } catch (RestClientException | IllegalStateException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not verify the program with Program Service.", exception);
        }
    }

    public record ProgramLookup(String assistanceType) {}
}
