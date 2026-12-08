package com.scopeledger.dto;

import java.util.List;

public record GeneratedProposalResponse(String executiveSummary, List<String> deliverablesList,
        List<SuggestedMilestoneResponse> suggestedMilestones, int estimatedDays) {}