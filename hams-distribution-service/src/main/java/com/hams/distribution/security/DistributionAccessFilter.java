package com.hams.distribution.security;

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
public class DistributionAccessFilter extends OncePerRequestFilter {
    private final byte[] staffToken;
    private final byte[] reportToken;

    public DistributionAccessFilter(@Value("${hams.distribution.staff-token:}") String token,
            @Value("${HAMS_REPORTING_SERVICE_TOKEN:}") String reportingToken) {
        staffToken = token.getBytes(StandardCharsets.UTF_8);
        reportToken = reportingToken.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String presented = request.getHeader("X-Hams-Service-Token");
        String path = request.getRequestURI();
        String reportPrefix = request.getContextPath() + "/api/distributions/";
        boolean reportingRoute = "GET".equals(request.getMethod()) &&
                (path.equals(reportPrefix + "report-counts") || path.equals(reportPrefix + "quality-candidates"));
        byte[] expected = reportingRoute ? reportToken : staffToken;
        if (expected.length >= 32 && presented != null
                && MessageDigest.isEqual(expected, presented.getBytes(StandardCharsets.UTF_8))) {
            chain.doFilter(request, response);
        } else {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        }
    }
}
