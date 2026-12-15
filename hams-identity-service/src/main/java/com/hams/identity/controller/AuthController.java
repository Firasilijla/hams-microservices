package com.hams.identity.controller;

import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
@RestController
public class AuthController {

    @GetMapping("/api/auth/csrf")
    public CsrfToken csrf(CsrfToken token) {
        return token;
    }

    @GetMapping("/api/auth/me")
    public AccountInfo currentAccount(Authentication authentication) {
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring("ROLE_".length()))
                .toList();

        return new AccountInfo(authentication.getName(), roles);
    }

    public record AccountInfo(String username, List<String> roles) {

    }

    @RequestMapping(
            path = "/api/auth/beneficiary-access",
            method = {RequestMethod.GET, RequestMethod.POST}
    )
    public Map<String, Boolean> checkBeneficiaryAccess() {
        return Map.of("allowed", true);
    }
}
