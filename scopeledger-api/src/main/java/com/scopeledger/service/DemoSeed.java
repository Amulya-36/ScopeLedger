package com.scopeledger.service;

import com.scopeledger.dto.*;
import com.scopeledger.repository.*;
import com.scopeledger.security.SessionUser;
import com.scopeledger.entity.Types.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DemoSeed implements CommandLineRunner {
    private static final String PASSWORD = "ScopeDemo2026!";
    private final UserRepository users;
    private final AccountsService accounts;
    private final ProposalService proposals;
    private final BillingService billing;

    @Override
    @Transactional
    public void run(String... args) {
        if (users.findByEmail("admin@scopeledger.test").isEmpty()) {
            accounts.register(new RegisterRequest("Ananya Rao", "admin@scopeledger.test", PASSWORD));
            var telangana = accounts.createClient(new ClientRequest("Deccan Studio", "Kavya Reddy",
                    "telangana@scopeledger.test", PASSWORD, null, "36AABCU9603R1ZM", "36", "Hyderabad, Telangana"));
            var karnataka = accounts.createClient(new ClientRequest("Canopy Systems", "Neel Joshi",
                    "karnataka@scopeledger.test", PASSWORD, null, "29AABCU9603R1ZM", "29", "Bengaluru, Karnataka"));
            var portal = new SessionUser(telangana.userId(), telangana.email(), Role.CLIENT);
            var active = proposals.send(proposals.create(proposal(telangana.id(), "Commerce platform refresh")).id());
            proposals.decide(active.id(), portal, true);
            billing.complete(proposals.listProjects(portal).get(0).milestones().get(0).id());
            proposals.send(proposals.create(proposal(karnataka.id(), "Customer onboarding portal")).id());
        }
        log.info("ScopeLedger dev credentials (all passwords {}): admin@scopeledger.test, telangana@scopeledger.test, karnataka@scopeledger.test", PASSWORD);
    }

    private ProposalRequest proposal(Long clientId, String title) {
        return new ProposalRequest(clientId, title, "Plan, implement and hand over a client-facing platform.",
                "Confirm workflows, deliver the core experience and support a structured handover.",
                new BigDecimal("180000.00"), LocalDate.now(ProposalService.INDIA).plusDays(30), 35,
                List.of(new PlannedMilestoneRequest("Discovery & design", "Confirm requirements and approve the design.", new BigDecimal("25.00")),
                        new PlannedMilestoneRequest("Build & review", "Implement and validate the core workflows.", new BigDecimal("50.00")),
                        new PlannedMilestoneRequest("Launch & handover", "Deliver reference material and release the platform.", new BigDecimal("25.00"))));
    }
}