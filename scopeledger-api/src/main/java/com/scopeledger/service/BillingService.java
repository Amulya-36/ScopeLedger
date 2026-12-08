package com.scopeledger.service;

import com.scopeledger.dto.InvoiceResponse;
import com.scopeledger.entity.*;
import com.scopeledger.entity.Types.*;
import com.scopeledger.repository.*;
import com.scopeledger.security.SessionUser;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import static com.scopeledger.service.ProposalService.*;

@Service
@RequiredArgsConstructor
public class BillingService {
    private final MilestoneRepository milestones;
    private final ProjectRepository projects;
    private final InvoiceRepository invoices;
    private final InvoiceCounterRepository counters;
    private final GstCalculatorService gst;
    private final AccountsService accounts;
    private final InvoicePdfService pdf;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public InvoiceResponse complete(Long milestoneId) {
        var milestone = milestones.lockById(milestoneId).orElseThrow(() -> missing("Milestone"));
        if (milestone.isBilled() || milestone.getStatus() == MilestoneStatus.COMPLETED) {
            throw conflict("Milestone has already been completed or billed");
        }
        var project = projects.lockById(milestone.getProject().getId()).orElseThrow(() -> missing("Project"));
        var client = project.getClient();
        var tax = gst.calculate(milestone.getAmount(), project.getProposal().getGstRate(), client.getGstin(), client.getStateCode());
        LocalDate today = LocalDate.now(INDIA);
        var invoice = new Invoice();
        invoice.setInvoiceNumber(nextNumber(today.getYear()));
        invoice.setClient(client);
        invoice.setMilestone(milestone);
        invoice.setSubtotal(tax.subtotal());
        invoice.setCgstAmount(tax.cgstAmount());
        invoice.setSgstAmount(tax.sgstAmount());
        invoice.setIgstAmount(tax.igstAmount());
        invoice.setGrandTotal(tax.grandTotal());
        invoice.setPlaceOfSupply(tax.effectiveStateCode());
        invoice.setBillingCompany(client.getCompanyName());
        invoice.setBillingGstin(client.getGstin());
        invoice.setBillingAddress(client.getBillingAddress());
        invoice.setIssueDate(today);
        invoice.setDueDate(today.plusDays(14));
        milestone.setStatus(MilestoneStatus.COMPLETED);
        milestone.setBilled(true);
        if (project.getMilestones().stream().allMatch(m -> m.getStatus() == MilestoneStatus.COMPLETED)) {
            project.setStatus(ProjectStatus.COMPLETED);
        }
        return Responses.invoice(invoices.save(invoice));
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> list(SessionUser actor) {
        var visible = actor.role() == Role.AGENCY_ADMIN ? invoices.findAll()
                : invoices.findAllByClientId(accounts.clientId(actor));
        return visible.stream().map(Responses::invoice).toList();
    }

    @Transactional(readOnly = true)
    public PdfDownload download(Long id, SessionUser actor) {
        var invoice = invoices.findById(id).orElseThrow(() -> missing("Invoice"));
        accounts.requireOwner(actor, invoice.getClient().getId());
        return new PdfDownload(invoice.getInvoiceNumber() + ".pdf", pdf.render(invoice));
    }

    @Transactional
    public InvoiceResponse markPaid(Long id) {
        var invoice = invoices.lockById(id).orElseThrow(() -> missing("Invoice"));
        if (invoice.getStatus() == InvoiceStatus.PAID) throw conflict("Invoice is already paid");
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaidDate(LocalDate.now(INDIA));
        return Responses.invoice(invoice);
    }

    private String nextNumber(int year) {
        counters.ensureYear(year);
        var counter = counters.lockById(year).orElseThrow();
        int next = counter.getLastNumber() + 1;
        if (next > 9999) throw conflict("Annual invoice number range is exhausted");
        counter.setLastNumber(next);
        return String.format(Locale.ROOT, "SL-%04d-%04d", year, next);
    }

    public record PdfDownload(String filename, byte[] data) {}
}
