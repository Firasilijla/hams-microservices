package com.hams.program.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class ProgramAccessFilter extends OncePerRequestFilter {

    private final String staffToken;
    private final String distributionToken;

    public ProgramAccessFilter(@Value("${hams.program.service-token:}") String staffToken,
                               @Value("${hams.distribution.service-token:}") String distributionToken) {
        this.staffToken = staffToken;
        this.distributionToken = distributionToken;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String presented = request.getHeader("X-Hams-Service-Token");
        if (matches(staffToken, presented)) {
            chain.doFilter(request, response);
        } else if (matches(distributionToken, presented)) {
            if ("GET".equals(request.getMethod()) && request.getServletPath().matches("/api/programs/[0-9]+")) {
                chain.doFilter(request, response);
            } else {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            }
        } else {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        }
    }

    private boolean matches(String expected, String provided) {
        return expected.length() >= 32 && provided != null && MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), provided.getBytes(StandardCharsets.UTF_8));
    }
}
