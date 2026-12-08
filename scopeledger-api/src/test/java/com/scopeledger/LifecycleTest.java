package com.scopeledger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.scopeledger.dto.*;
import com.scopeledger.entity.Types.InvoiceStatus;
import com.scopeledger.repository.InvoiceRepository;
import com.scopeledger.service.InvoiceReminderScheduler;
import com.scopeledger.service.ProposalService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LifecycleTest {
    private static final String PASSWORD = "ScopeDemo2026!";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired InvoiceRepository invoices;
    @Autowired InvoiceReminderScheduler scheduler;
    @Autowired TransactionTemplate transactions;

    @Test
    void scopesTheClientLifecycleAndCreatesExactlyOneInvoicePerMilestone() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/api/projects")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.path").value("/api/projects"));
        String admin = token(postJson("/api/auth/register", null, new RegisterRequest("Admin", "admin@example.test", PASSWORD))
                .andExpect(status().isCreated()).andReturn());
        var tg = createClient(admin, "Telangana", "36");
        var ka = createClient(admin, "Karnataka", "29");
        String telangana = login("36@example.test");
        String karnataka = login("29@example.test");
        mvc.perform(get("/api/clients").header("Authorization", telangana)).andExpect(status().isForbidden());
        postJson("/api/proposals/generate-ai", admin, new GenerateProposalRequest("Build an onboarding portal"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.suggestedMilestones.length()").value(3));

        long tgProposal = createProposal(admin, tg.path("id").asLong());
        long kaProposal = createProposal(admin, ka.path("id").asLong());
        mvc.perform(get("/api/proposals").header("Authorization", telangana)).andExpect(jsonPath("$.length()").value(0));
        decision(tgProposal, "approve", telangana).andExpect(status().isConflict());
        decision(tgProposal, "send", admin).andExpect(status().isOk());
        decision(kaProposal, "send", admin).andExpect(status().isOk());
        mvc.perform(get("/api/proposals").header("Authorization", telangana)).andExpect(jsonPath("$.length()").value(1));
        decision(tgProposal, "approve", karnataka).andExpect(status().isForbidden());
        decision(tgProposal, "approve", admin).andExpect(status().isForbidden());
        decision(tgProposal, "approve", telangana).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
        decision(tgProposal, "approve", telangana).andExpect(status().isConflict());
        decision(kaProposal, "approve", karnataka).andExpect(status().isOk());

        var project = project(telangana);
        var tgMilestones = project.path("milestones");
        assertThat(tgMilestones.get(0).path("amount").decimalValue()
                .add(tgMilestones.get(1).path("amount").decimalValue())).isEqualByComparingTo("100.01");
        mvc.perform(get("/api/projects/{id}", project.path("id").asLong()).header("Authorization", karnataka))
                .andExpect(status().isForbidden());

        long tgMilestone = tgMilestones.get(0).path("id").asLong();
        long kaMilestone = project(karnataka).path("milestones").get(0).path("id").asLong();
        complete(tgMilestone, telangana).andExpect(status().isForbidden());
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(3);
        MvcResult first;
        MvcResult second;
        try {
            var a = executor.submit(() -> { start.await(); return complete(tgMilestone, admin).andReturn(); });
            var duplicate = executor.submit(() -> { start.await(); return complete(tgMilestone, admin).andReturn(); });
            var b = executor.submit(() -> { start.await(); return complete(kaMilestone, admin).andReturn(); });
            start.countDown();
            var original = a.get(30, TimeUnit.SECONDS);
            var repeated = duplicate.get(30, TimeUnit.SECONDS);
            assertThat(List.of(original.getResponse().getStatus(), repeated.getResponse().getStatus()))
                    .containsExactlyInAnyOrder(200, 409);
            first = original.getResponse().getStatus() == 200 ? original : repeated;
            second = b.get(30, TimeUnit.SECONDS);
            assertThat(second.getResponse().getStatus()).isEqualTo(200);
        } finally {
            executor.shutdownNow();
        }
        var localInvoice = body(first);
        var interstateInvoice = body(second);
        assertThat(localInvoice.path("invoiceNumber").asText()).matches("SL-[0-9]{4}-[0-9]{4}");
        assertThat(localInvoice.path("invoiceNumber")).isNotEqualTo(interstateInvoice.path("invoiceNumber"));
        assertThat(localInvoice.path("cgstAmount").decimalValue()).isEqualByComparingTo("4.50");
        assertThat(localInvoice.path("sgstAmount").decimalValue()).isEqualByComparingTo("4.50");
        assertThat(localInvoice.path("igstAmount").decimalValue()).isEqualByComparingTo("0.00");
        assertThat(interstateInvoice.path("igstAmount").decimalValue()).isEqualByComparingTo("9.00");
        assertThat(interstateInvoice.path("cgstAmount").decimalValue()).isEqualByComparingTo("0.00");
        complete(tgMilestones.get(1).path("id").asLong(), admin).andExpect(status().isOk());
        assertThat(project(telangana).path("status").asText()).isEqualTo("COMPLETED");

        long invoiceId = localInvoice.path("id").asLong();
        mvc.perform(get("/api/invoices").header("Authorization", karnataka)).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get("/api/invoices/{id}/pdf", invoiceId).header("Authorization", karnataka)).andExpect(status().isForbidden());
        byte[] pdf = mvc.perform(get("/api/invoices/{id}/pdf", invoiceId).header("Authorization", telangana))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        var reader = new PdfReader(pdf);
        try {
            assertThat(new PdfTextExtractor(reader).getTextFromPage(1))
                    .contains("TAX INVOICE", "36AABCU9603R1ZM", "998314", "INR 4.50", "INR 59.01");
        } finally {
            reader.close();
        }
        Files.write(Files.createDirectories(Path.of("target")).resolve("verification-invoice.pdf"), pdf);

        transactions.executeWithoutResult(tx -> invoices.findById(invoiceId).orElseThrow()
                .setDueDate(LocalDate.now(ProposalService.INDIA).minusDays(1)));
        scheduler.remind();
        assertThat(invoices.findById(invoiceId).orElseThrow().getStatus()).isEqualTo(InvoiceStatus.OVERDUE);
        mvc.perform(patch("/api/invoices/{id}/mark-paid", invoiceId).header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAID"));
        mvc.perform(patch("/api/invoices/{id}/mark-paid", invoiceId).header("Authorization", admin)).andExpect(status().isConflict());

        mvc.perform(get("/api/analytics/dashboard").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalRevenue").value(50.01))
                .andExpect(jsonPath("$.totalGstCollected").value(9.00)).andExpect(jsonPath("$.activeProjects").value(1));
        mvc.perform(get("/api/analytics/dashboard").header("Authorization", telangana)).andExpect(status().isForbidden());
        var export = mvc.perform(get("/api/analytics/gstr1-csv").header("Authorization", admin))
                .andExpect(request().asyncStarted()).andReturn();
        mvc.perform(asyncDispatch(export)).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(localInvoice.path("invoiceNumber").asText())));
    }

    private JsonNode createClient(String admin, String company, String state) throws Exception {
        var request = new ClientRequest(company, "Client Contact", state + "@example.test", PASSWORD, null,
                state + "AABCU9603R1ZM", "36", "Billing address");
        return body(postJson("/api/clients", admin, request).andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist()).andExpect(jsonPath("$.stateCode").value(state)).andReturn());
    }

    private long createProposal(String admin, long clientId) throws Exception {
        var request = new ProposalRequest(clientId, "Onboarding portal", "Rough notes", "Scope and deliverables",
                new BigDecimal("100.01"), LocalDate.now(ProposalService.INDIA).plusDays(15), 20,
                List.of(new PlannedMilestoneRequest("Build", "Implement agreed features", new BigDecimal("50.00")),
                        new PlannedMilestoneRequest("Release", "Hand over the solution", new BigDecimal("50.00"))));
        return body(postJson("/api/proposals", admin, request).andExpect(status().isCreated()).andReturn()).path("id").asLong();
    }

    private JsonNode project(String actor) throws Exception {
        return body(mvc.perform(get("/api/projects").header("Authorization", actor)).andExpect(status().isOk()).andReturn()).get(0);
    }

    private String login(String email) throws Exception {
        return token(postJson("/api/auth/login", null, new LoginRequest(email, PASSWORD)).andExpect(status().isOk()).andReturn());
    }

    private String token(MvcResult result) throws Exception { return "Bearer " + body(result).path("token").asText(); }
    private JsonNode body(MvcResult result) throws Exception { return json.readTree(result.getResponse().getContentAsByteArray()); }

    private ResultActions decision(long id, String action, String actor) throws Exception {
        return mvc.perform(post("/api/proposals/{id}/{action}", id, action).header("Authorization", actor));
    }

    private ResultActions complete(long id, String actor) throws Exception {
        return mvc.perform(patch("/api/milestones/{id}/complete", id).header("Authorization", actor));
    }

    private ResultActions postJson(String path, String actor, Object data) throws Exception {
        var request = post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(data));
        if (actor != null) request.header("Authorization", actor);
        return mvc.perform(request);
    }
}