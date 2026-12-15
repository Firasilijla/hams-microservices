package com.hams.identity.controller;

import com.hams.identity.model.StaffAccount;
import com.hams.identity.model.StaffRole;
import com.hams.identity.repository.StaffAccountRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.List;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/staff")
public class StaffManagementController {

    private final StaffAccountRepository accounts;
    private final PasswordEncoder encoder;
    private final SessionRegistry sessions;

    public StaffManagementController(StaffAccountRepository accounts, PasswordEncoder encoder,
                                     SessionRegistry sessions) {
        this.accounts = accounts;
        this.encoder = encoder;
        this.sessions = sessions;
    }

    @PutMapping("/{id}")
    @Transactional
    public StaffView update(@PathVariable long id, @Valid @RequestBody UpdateStaffRequest request,
                            Principal principal) {
        StaffAccount account = accountToChange(id, principal);
        boolean roleChanged = account.getRole() != request.role();
        if (roleChanged && account.getUsername().equals(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot change your own role.");
        }
        account.updateProfile(request.fullName().strip(), request.role());
        if (roleChanged) {
            expireAfterCommit(account.getUsername());
        }
        return StaffView.from(account);
    }

    @PutMapping("/{id}/status")
    @Transactional
    public StaffView changeStatus(@PathVariable long id, @Valid @RequestBody StaffStatusRequest request,
                                  Principal principal) {
        StaffAccount account = accountToChange(id, principal);
        if (!request.enabled() && account.getUsername().equals(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot deactivate your own account.");
        }
        if (account.isEnabled() != request.enabled()) {
            account.setEnabled(request.enabled());
            expireAfterCommit(account.getUsername());
        }
        return StaffView.from(account);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(@PathVariable long id, Principal principal) {
        StaffAccount account = accountToChange(id, principal);
        if (account.getUsername().equals(principal.getName())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot delete your own account.");
        }
        accounts.delete(account);
        expireAfterCommit(account.getUsername());
    }

    private StaffAccount accountToChange(long id, Principal principal) {
        String actor = principal.getName();
        List<StaffAccount> locked = accounts.lockForChange(id, actor);
        boolean stillAdmin = locked.stream().anyMatch(account ->
                actor.equals(account.getUsername()) && account.isEnabled() && account.getRole() == StaffRole.ADMIN);
        if (!stillAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return locked.stream().filter(account -> account.getId() == id).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void expireAfterCommit(String username) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                sessions.getAllPrincipals().stream()
                        .filter(principal -> principal instanceof UserDetails user
                                && username.equals(user.getUsername()))
                        .flatMap(principal -> sessions.getAllSessions(principal, false).stream())
                        .forEach(SessionInformation::expireNow);
            }
        });
    }

    public record UpdateStaffRequest(@NotBlank @Size(max = 150) String fullName,
                                     @NotNull StaffRole role) {
    }

    public record StaffStatusRequest(@NotNull Boolean enabled) {
    }

    @GetMapping
    public List<StaffView> list() {
        return accounts.findAll(Sort.by("username")).stream().map(StaffView::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffView create(@Valid @RequestBody StaffRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password exceeds 72 bytes.");
        }
        String username = request.username().toLowerCase(Locale.ROOT);
        StaffAccount account = new StaffAccount(username, request.fullName().strip(),
                encoder.encode(request.password()), request.role());
        try {
            return StaffView.from(accounts.saveAndFlush(account));
        } catch (DataIntegrityViolationException exception) {
            if (accounts.findByUsername(username).isPresent()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already in use.");
            }
            throw exception;
        }
    }

    public record StaffRequest(
            @NotBlank @Pattern(regexp = "[a-zA-Z0-9._-]{3,60}") String username,
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(min = 12, max = 72) String password,
            @NotNull StaffRole role
    ) {
    }

    public record StaffView(Long id, String username, String fullName, StaffRole role, boolean enabled) {
        static StaffView from(StaffAccount account) {
            return new StaffView(account.getId(), account.getUsername(), account.getFullName(),
                    account.getRole(), account.isEnabled());
        }
    }
}
