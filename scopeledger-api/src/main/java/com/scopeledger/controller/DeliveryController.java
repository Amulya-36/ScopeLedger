package com.scopeledger.controller;

import com.scopeledger.dto.*;
import com.scopeledger.service.*;
import com.scopeledger.security.SessionUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DeliveryController {
    private final ProposalService proposals;
    private final ProposalAiService ai;

    @PostMapping("/proposals/generate-ai")
    @PreAuthorize("hasRole('AGENCY_ADMIN')")
    public GeneratedProposalResponse generate(@Valid @RequestBody GenerateProposalRequest request) {
        return ai.generate(request.rawRequirementNotes());
    }

    @PostMapping("/proposals")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('AGENCY_ADMIN')")
    public ProposalResponse create(@Valid @RequestBody ProposalRequest request) { return proposals.create(request); }

    @GetMapping("/proposals")
    @PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'CLIENT')")
    public List<ProposalResponse> list(@AuthenticationPrincipal SessionUser actor) { return proposals.list(actor); }

    @PostMapping("/proposals/{id}/send")
    @PreAuthorize("hasRole('AGENCY_ADMIN')")
    public ProposalResponse send(@PathVariable Long id) { return proposals.send(id); }

    @PostMapping("/proposals/{id}/approve")
    @PreAuthorize("hasRole('CLIENT')")
    public ProposalResponse approve(@PathVariable Long id, @AuthenticationPrincipal SessionUser actor) {
        return proposals.decide(id, actor, true);
    }

    @PostMapping("/proposals/{id}/reject")
    @PreAuthorize("hasRole('CLIENT')")
    public ProposalResponse reject(@PathVariable Long id, @AuthenticationPrincipal SessionUser actor) {
        return proposals.decide(id, actor, false);
    }

    @GetMapping("/projects")
    @PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'CLIENT')")
    public List<ProjectResponse> projects(@AuthenticationPrincipal SessionUser actor) { return proposals.listProjects(actor); }

    @GetMapping("/projects/{id}")
    @PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'CLIENT')")
    public ProjectResponse project(@PathVariable Long id, @AuthenticationPrincipal SessionUser actor) {
        return proposals.project(id, actor);
    }
}