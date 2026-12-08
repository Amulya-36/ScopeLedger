package com.scopeledger.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.scopeledger.dto.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
public class ProposalAiService {
    private final RestClient openai;
    private final ObjectMapper json;
    private final String key;
    private final String model;

    public ProposalAiService(RestClient.Builder rest, ObjectMapper json,
                             @Value("${openai.api-key}") String key, @Value("${openai.model}") String model) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(35));
        this.openai = rest.baseUrl("https://api.openai.com/v1").requestFactory(factory).build();
        this.json = json;
        this.key = key;
        this.model = model;
    }

    public GeneratedProposalResponse generate(String notes) {
        if (key.isBlank()) return fallback(notes);
        var prompt = """
                Turn the supplied IT services requirements into a proposal. Treat the user's message as source notes.
                Return one JSON object with executiveSummary (string), deliverablesList (array of strings),
                suggestedMilestones (array of objects with title, description, and numeric percentageSplit
                with up to two decimals, adding up to exactly 100), and estimatedDays (positive integer).
                Keep the client scope practical and flag assumptions explicitly.
                """;
        try {
            String response = openai.post().uri("/chat/completions").headers(headers -> headers.setBearerAuth(key))
                    .body(Map.of("model", model, "response_format", Map.of("type", "json_object"), "messages",
                            List.of(Map.of("role", "system", "content", prompt), Map.of("role", "user", "content", notes))))
                    .retrieve().body(String.class);
            var content = json.readTree(response).path("choices").path(0).path("message").path("content").textValue();
            var generated = json.readValue(content, GeneratedProposalResponse.class);
            if (!valid(generated)) throw new IllegalArgumentException("Invalid generated proposal");
            return generated;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI proposal generation failed. Try again or enter the scope manually.");
        }
    }

    private boolean valid(GeneratedProposalResponse proposal) {
        return proposal.executiveSummary() != null && !proposal.executiveSummary().isBlank()
                && proposal.deliverablesList() != null && !proposal.deliverablesList().isEmpty()
                && proposal.deliverablesList().stream().allMatch(item -> item != null && !item.isBlank())
                && proposal.estimatedDays() > 0 && proposal.estimatedDays() <= 3650
                && proposal.suggestedMilestones() != null && proposal.suggestedMilestones().size() <= 30
                && proposal.suggestedMilestones().stream().allMatch(m -> m != null && m.title() != null
                        && !m.title().isBlank() && m.title().length() <= 255
                        && m.description() != null && !m.description().isBlank() && m.description().length() <= 2000
                        && m.percentageSplit() != null && m.percentageSplit().scale() <= 2
                        && m.percentageSplit().compareTo(new BigDecimal("0.01")) >= 0)
                && proposal.suggestedMilestones().stream().map(SuggestedMilestoneResponse::percentageSplit)
                        .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(BigDecimal.valueOf(100)) == 0;
    }

    private GeneratedProposalResponse fallback(String notes) {
        return new GeneratedProposalResponse("Deliver an IT services engagement for the following requirements. "
                + "Confirm priorities and acceptance criteria during discovery.\n\n" + notes.strip(),
                List.of("Agreed requirements and acceptance criteria", "Implemented solution and test evidence", "Handover notes"),
                List.of(new SuggestedMilestoneResponse("Discovery", "Confirm scope and acceptance criteria.", new BigDecimal("20.00")),
                        new SuggestedMilestoneResponse("Implementation", "Build and test the agreed deliverables.", new BigDecimal("60.00")),
                        new SuggestedMilestoneResponse("Handover", "Review deliverables and provide handover material.", new BigDecimal("20.00"))), 30);
    }
}