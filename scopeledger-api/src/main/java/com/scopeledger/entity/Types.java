package com.scopeledger.entity;

public final class Types {
    private Types() {}
    public enum Role { AGENCY_ADMIN, CLIENT }
    public enum LeadStatus { NEW_LEAD, PROPOSAL_SENT, ACTIVE_CLIENT, CLOSED }
    public enum ProposalStatus { DRAFT, SENT_TO_CLIENT, APPROVED, REJECTED }
    public enum ProjectStatus { IN_PROGRESS, COMPLETED, ON_HOLD }
    public enum MilestoneStatus { PENDING, IN_REVIEW, COMPLETED }
    public enum InvoiceStatus { UNPAID, PAID, OVERDUE }
}