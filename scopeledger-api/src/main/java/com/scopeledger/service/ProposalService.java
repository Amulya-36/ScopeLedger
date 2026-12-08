package com.scopeledger.service;

import com.scopeledger.dto.*;
import com.scopeledger.entity.*;
import com.scopeledger.entity.Types.*;
import com.scopeledger.repository.*;
import com.scopeledger.security.SessionUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static com.scopeledger.service.GstCalculatorService.money;

@Service
@RequiredArgsConstructor
public class ProposalService {
    public static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private final ClientRepository clients;
    private final ProposalRepository proposals;
    private final ProjectRepository projects;
    private final AccountsService accounts;
    private final AgencySettings agency;

    @Transactional
    public ProposalResponse create(ProposalRequest request) {
        var client = clients.findById(request.clientId()).orElseThrow(() -> missing("Client"));
        var proposal = new Proposal();
        proposal.setClient(client);
        proposal.setTitle(request.title());
        proposal.setRawRequirementNotes(request.rawRequirementNotes());
        proposal.setAiGeneratedScope(request.aiGeneratedScope());
        proposal.setEstimatedAmount(money(request.estimatedAmount()));
        proposal.setGstRate(money(agency.getGstRate()));
        proposal.setValidUntil(request.validUntil());
        proposal.setEstimatedDays(request.estimatedDays() == null ? 30 : request.estimatedDays());
        BigDecimal percentage = GstCalculatorService.ZERO;
        BigDecimal allocated = GstCalculatorService.ZERO;
        for (var item : request.milestones()) {
            percentage = percentage.add(item.percentageSplit());
            BigDecimal next = money(proposal.getEstimatedAmount().multiply(percentage).movePointLeft(2));
            var milestone = new ProposalMilestone();
            milestone.setProposal(proposal);
            milestone.setTitle(item.title());
            milestone.setDescription(item.description());
            milestone.setPercentageSplit(item.percentageSplit());
            milestone.setAmount(next.subtract(allocated));
            milestone.setSortOrder(proposal.getMilestones().size());
            proposal.getMilestones().add(milestone);
            allocated = next;
        }
        if (percentage.compareTo(new BigDecimal("100.00")) != 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Milestone percentages must add up to 100");
        }
        return Responses.proposal(proposals.save(proposal));
    }

    @Transactional(readOnly = true)
    public List<ProposalResponse> list(SessionUser actor) {
        if (actor.role() == Role.AGENCY_ADMIN) return proposals.findAll().stream().map(Responses::proposal).toList();
        return proposals.findAllByClientId(accounts.clientId(actor)).stream()
                .filter(p -> p.getStatus() != ProposalStatus.DRAFT).map(Responses::proposal).toList();
    }

    @Transactional
    public ProposalResponse send(Long id) {
        var proposal = locked(id);
        requireStatus(proposal, ProposalStatus.DRAFT);
        proposal.setStatus(ProposalStatus.SENT_TO_CLIENT);
        clients.advanceLead(proposal.getClient().getId(), LeadStatus.NEW_LEAD, LeadStatus.PROPOSAL_SENT);
        return Responses.proposal(proposal);
    }

    @Transactional
    public ProposalResponse decide(Long id, SessionUser actor, boolean approve) {
        var proposal = locked(id);
        accounts.requireOwner(actor, proposal.getClient().getId());
        requireStatus(proposal, ProposalStatus.SENT_TO_CLIENT);
        if (approve) {
            proposal.setStatus(ProposalStatus.APPROVED);
            clients.setLeadStatus(proposal.getClient().getId(), LeadStatus.ACTIVE_CLIENT);
            createProject(proposal);
        } else {
            proposal.setStatus(ProposalStatus.REJECTED);
        }
        return Responses.proposal(proposal);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> listProjects(SessionUser actor) {
        var visible = actor.role() == Role.AGENCY_ADMIN ? projects.findAll()
                : projects.findAllByClientId(accounts.clientId(actor));
        return visible.stream().map(Responses::project).toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse project(Long id, SessionUser actor) {
        var project = projects.findById(id).orElseThrow(() -> missing("Project"));
        accounts.requireOwner(actor, project.getClient().getId());
        return Responses.project(project);
    }

    private void createProject(Proposal proposal) {
        var project = new Project();
        project.setProposal(proposal);
        project.setClient(proposal.getClient());
        project.setProjectName(proposal.getTitle());
        project.setStartDate(LocalDate.now(INDIA));
        project.setDeadline(project.getStartDate().plusDays(proposal.getEstimatedDays()));
        int count = proposal.getMilestones().size();
        for (var plan : proposal.getMilestones()) {
            var milestone = new Milestone();
            milestone.setProject(project);
            milestone.setTitle(plan.getTitle());
            milestone.setDescription(plan.getDescription());
            milestone.setAmount(plan.getAmount());
            long days = ((long) proposal.getEstimatedDays() * (plan.getSortOrder() + 1) + count - 1) / count;
            milestone.setDueDate(project.getStartDate().plusDays(days));
            project.getMilestones().add(milestone);
        }
        projects.save(project);
    }

    private Proposal locked(Long id) {
        return proposals.lockById(id).orElseThrow(() -> missing("Proposal"));
    }

    private void requireStatus(Proposal p, ProposalStatus required) {
        if (p.getStatus() != required) throw conflict("Proposal must be " + required);
    }

    static ResponseStatusException missing(String resource) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, resource + " not found");
    }

    static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}