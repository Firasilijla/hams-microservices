package com.hams.identity.security;

import com.hams.identity.repository.StaffAccountRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.session.HttpSessionEventPublisher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(StaffAccountRepository accounts) {
        return username -> accounts.findByUsername(username)
                .map(account -> User.withUsername(account.getUsername())
                .password(account.getPasswordHash())
                .roles(account.getRole().name())
                .disabled(!account.isEnabled())
                .build())
                .orElseThrow(()
                        -> new UsernameNotFoundException("Staff account not found"));
    }

    @Bean
    public SessionRegistry staffSessions() {
        return new SessionRegistryImpl();
    }

    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SessionRegistry staffSessions) throws Exception {
        http.authorizeHttpRequests(requests -> requests
                .requestMatchers("/staff/login.html", "/staff/portal.css",
                                "/staff/portal.js", "/api/auth/csrf").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/staff/reports.html", "/staff/reports.js", "/api/staff/reports/**")
                .hasAnyRole("ADMIN", "MONITORING_OFFICER")
                .requestMatchers("/staff/programs.html", "/staff/programs.js",
                        "/api/staff/programs", "/api/staff/programs/**",
                        "/staff/distributions.html", "/staff/distributions.js",
                        "/api/staff/distributions", "/api/staff/distributions/**")
                .hasAnyRole("ADMIN", "DISTRIBUTION_OFFICER")
                        .requestMatchers("/staff/beneficiaries.html", "/staff/beneficiaries.js",
                                "/api/staff/beneficiaries", "/api/staff/beneficiaries/**")
                        .hasAnyRole("ADMIN", "REGISTRATION_OFFICER")
                .requestMatchers("/api/auth/beneficiary-access")
                .hasAnyRole("ADMIN", "REGISTRATION_OFFICER")
                .anyRequest().authenticated())
                .exceptionHandling(errors -> errors.defaultAuthenticationEntryPointFor(
                new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                request -> request.getRequestURI().startsWith(request.getContextPath() + "/api/")))
                .sessionManagement(session -> session.maximumSessions(-1)
                .sessionRegistry(staffSessions)
                .expiredSessionStrategy(event -> {
                    if (event.getRequest().getRequestURI().startsWith(event.getRequest().getContextPath() + "/api/")) {
                        event.getResponse().setStatus(401);
                    } else {
                        event.getResponse().setStatus(303);
                        event.getResponse().setHeader("Location", "/staff/login.html");
                    }
                }))
                .formLogin(form -> form
                .loginPage("/staff/login.html")
                .loginProcessingUrl("/staff/login")
                .successHandler((request, response, authentication) -> {
                    response.setStatus(303);
                    response.setHeader("Location", "/staff/dashboard.html");
                })
                .failureHandler((request, response, failure) -> {
                    response.setStatus(303);
                    response.setHeader("Location", "/staff/login.html?error");
                })
                .permitAll())
                .logout(logout -> logout.logoutUrl("/staff/logout")
                .logoutSuccessHandler((request, response, authentication) -> {
                    response.setStatus(303);
                    response.setHeader("Location", "/staff/login.html");
                }));

        return http.build();
    }
}
