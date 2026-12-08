package com.scopeledger.service;

import com.scopeledger.dto.*;
import com.scopeledger.entity.Invoice;
import com.scopeledger.entity.Types.*;
import com.scopeledger.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Function;
import java.util.stream.IntStream;

import static com.scopeledger.service.GstCalculatorService.ZERO;
import static com.scopeledger.service.ProposalService.INDIA;

@Service
@RequiredArgsConstructor
public class AnalyticsService {
    private final InvoiceRepository invoices;
    private final ProjectRepository projects;

    @Transactional(readOnly = true)
    public DashboardResponse dashboard() {
        var all = invoices.findAll();
        var paid = all.stream().filter(this::paid).toList();
        var open = all.stream().filter(i -> !paid(i)).toList();
        YearMonth current = YearMonth.now(INDIA);
        var monthly = IntStream.rangeClosed(-5, 0).mapToObj(current::plusMonths)
                .map(month -> monthly(month, paid, open)).toList();
        long active = projects.countByStatus(ProjectStatus.IN_PROGRESS);
        return new DashboardResponse(sum(paid, Invoice::getSubtotal), sum(open, Invoice::getGrandTotal), active,
                sum(paid, i -> i.getGrandTotal().subtract(i.getSubtotal())), monthly);
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> monthlyInvoices(YearMonth month) {
        return invoices.findAllByIssueDateBetweenOrderByInvoiceNumber(month.atDay(1), month.atEndOfMonth())
                .stream().map(Responses::invoice).toList();
    }

    private MonthlyTotalsResponse monthly(YearMonth month, List<Invoice> paid, List<Invoice> open) {
        var collected = paid.stream().filter(i -> month.equals(YearMonth.from(
                i.getPaidDate() == null ? i.getIssueDate() : i.getPaidDate()))).toList();
        var pending = open.stream().filter(i -> month.equals(YearMonth.from(i.getIssueDate()))).toList();
        return new MonthlyTotalsResponse(month.toString(), sum(collected, Invoice::getSubtotal),
                sum(pending, Invoice::getGrandTotal), sum(collected, Invoice::getCgstAmount),
                sum(collected, Invoice::getSgstAmount), sum(collected, Invoice::getIgstAmount));
    }

    private boolean paid(Invoice invoice) {
        return invoice.getStatus() == InvoiceStatus.PAID;
    }

    private BigDecimal sum(List<Invoice> invoices, Function<Invoice, BigDecimal> value) {
        return invoices.stream().map(value).reduce(ZERO, BigDecimal::add);
    }
}