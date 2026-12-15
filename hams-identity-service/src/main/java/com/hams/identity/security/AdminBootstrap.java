package com.hams.identity.security;

import com.hams.identity.model.StaffAccount;
import com.hams.identity.model.StaffRole;
import com.hams.identity.repository.StaffAccountRepository;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminBootstrap {

    @Bean
    public ApplicationRunner createFirstAdmin(
            StaffAccountRepository accounts,
            PasswordEncoder encoder,
            @Value("${HAMS_BOOTSTRAP_ADMIN_PASSWORD:}") String password) {

        return args -> {
            if (password.isEmpty() || accounts.findByUsername("admin").isPresent()) {
                return;
            }

            if (password.isBlank() || password.length() < 12
                    || password.getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new IllegalArgumentException(
                        "The bootstrap password must have at least 12 characters "
                        + "and fit within 72 UTF-8 bytes.");
            }

            accounts.save(new StaffAccount(
                    "admin",
                    "HAMS Administrator",
                    encoder.encode(password),
                    StaffRole.ADMIN
            ));
        };
    }
}