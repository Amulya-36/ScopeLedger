package com.scopeledger.service;

import com.scopeledger.dto.*;
import com.scopeledger.entity.*;
import com.scopeledger.entity.Types.Role;
import com.scopeledger.repository.*;
import com.scopeledger.security.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AccountsService {
    private final UserRepository users;
    private final ClientRepository clients;
    private final PasswordEncoder passwords;
    private final JwtTokenProvider tokens;
    private final AgencySettings agency;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!agency.isSignupEnabled()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agency signup is disabled");
        return auth(create(request.fullName(), request.email(), request.password(), Role.AGENCY_ADMIN));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        var user = users.findByEmail(email(request.email()))
                .filter(account -> request.password().getBytes(StandardCharsets.UTF_8).length <= 72
                        && passwords.matches(request.password(), account.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return auth(user);
    }

    @Transactional
    public ClientResponse createClient(ClientRequest request) {
        Client client = new Client();
        client.setUser(create(request.contactPerson(), request.email(), request.password(), Role.CLIENT));
        client.setCompanyName(request.companyName());
        client.setContactPerson(request.contactPerson());
        client.setPhone(request.phone());
        client.setGstin(request.gstin());
        client.setStateCode(GstCalculatorService.effectiveState(request.gstin(), request.stateCode()));
        client.setBillingAddress(request.billingAddress());
        return Responses.client(clients.save(client));
    }

    @Transactional(readOnly = true)
    public List<ClientResponse> listClients() {
        return clients.findAll().stream().map(Responses::client).toList();
    }

    public Long clientId(SessionUser session) {
        return clients.findByUserId(session.userId()).map(Client::getId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "No linked client account"));
    }

    public void requireOwner(SessionUser session, Long owner) {
        if (session.role() == Role.CLIENT && !owner.equals(clientId(session))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This record belongs to another client");
        }
    }

    private User create(String name, String email, String password, Role role) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 UTF-8 bytes");
        }
        String normalized = email(email);
        if (users.findByEmail(normalized).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        User user = new User();
        user.setFullName(name);
        user.setEmail(normalized);
        user.setPassword(passwords.encode(password));
        user.setRole(role);
        return users.save(user);
    }

    private AuthResponse auth(User user) {
        var session = new SessionUser(user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(tokens.issue(session), session.role(), session.userId(), user.getFullName());
    }

    private String email(String raw) {
        return raw.trim().toLowerCase(Locale.ROOT);
    }
}