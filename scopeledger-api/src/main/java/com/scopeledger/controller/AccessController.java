package com.scopeledger.controller;

import com.scopeledger.dto.*;
import com.scopeledger.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AccessController {
    private final AccountsService accounts;

    @GetMapping("/health")
    public HealthResponse health() { return new HealthResponse("UP"); }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) { return accounts.register(request); }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) { return accounts.login(request); }

    @PostMapping("/clients")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AGENCY_ADMIN')")
    public ClientResponse createClient(@Valid @RequestBody ClientRequest request) { return accounts.createClient(request); }

    @GetMapping("/clients")
    @PreAuthorize("hasRole('AGENCY_ADMIN')")
    public List<ClientResponse> listClients() { return accounts.listClients(); }
}