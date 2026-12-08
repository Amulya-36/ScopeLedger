package com.scopeledger.service;

import com.scopeledger.dto.*;
import com.scopeledger.entity.*;

final class Responses {
    private Responses() {}

    static ClientResponse client(Client c) {
        return new ClientResponse(c.getId(), c.getUser().getId(), c.getCompanyName(), c.getContactPerson(),
                c.getUser().getEmail(), c.getPhone(), c.getGstin(), c.getStateCode(), c.getBillingAddress(), c.getLeadStatus());
    }

    static ProposalResponse proposal(Proposal p) {
        return new ProposalResponse(p.getId(), p.getClient().getId(), p.getClient().getCompanyName(), p.getTitle(),
                p.getRawRequirementNotes(), p.getAiGeneratedScope(), p.getEstimatedAmount(), p.getGstRate(),
                p.getStatus(), p.getValidUntil(), p.getCreatedAt(), p.getEstimatedDays(),
                p.getMilestones().stream().map(Responses::planned).toList());
    }

    static PlannedMilestoneResponse planned(ProposalMilestone m) {
        return new PlannedMilestoneResponse(m.getId(), m.getTitle(), m.getDescription(), m.getPercentageSplit(), m.getAmount(), m.getSortOrder());
    }

    static ProjectResponse project(Project p) {
        return new ProjectResponse(p.getId(), p.getClient().getId(), p.getClient().getCompanyName(), p.getProposal().getId(),
                p.getProjectName(), p.getStartDate(), p.getDeadline(), p.getStatus(),
                p.getMilestones().stream().map(Responses::milestone).toList());
    }

    static MilestoneResponse milestone(Milestone m) {
        return new MilestoneResponse(m.getId(), m.getTitle(), m.getDescription(), m.getDeliverableUrl(),
                m.getAmount(), m.getDueDate(), m.getStatus(), m.isBilled());
    }

    static InvoiceResponse invoice(Invoice i) {
        return new InvoiceResponse(i.getId(), i.getInvoiceNumber(), i.getClient().getId(), i.getBillingCompany(),
                i.getMilestone() == null ? null : i.getMilestone().getId(), i.getBillingGstin(), i.getPlaceOfSupply(),
                i.getSacCode(), i.getSubtotal(), i.getCgstAmount(), i.getSgstAmount(), i.getIgstAmount(),
                i.getGrandTotal(), i.getStatus(), i.getIssueDate(), i.getDueDate());
    }
}