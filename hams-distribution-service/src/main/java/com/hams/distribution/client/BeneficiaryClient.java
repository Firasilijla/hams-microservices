package com.hams.distribution.client;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
public class BeneficiaryClient {

    private final RestClient restClient;

    public BeneficiaryClient(@LoadBalanced RestClient.Builder builder,
            @Value("${hams.distribution.service-token:}") String token) {
        this.restClient = builder
                .baseUrl("http://hams-beneficiary-service")
                .defaultHeader("X-Hams-Service-Token", token)
                .build();
    }

    public boolean exists(Long beneficiaryId) {
        try {
            restClient.get()
                    .uri("/api/beneficiaries/{id}", beneficiaryId)
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.NotFound exception) {
            return false;
        }
    }
}
