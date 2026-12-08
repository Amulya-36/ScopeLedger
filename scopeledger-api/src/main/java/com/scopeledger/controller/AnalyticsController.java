package com.scopeledger.controller;

import com.scopeledger.dto.DashboardResponse;
import com.scopeledger.service.AnalyticsService;
import com.scopeledger.service.ProposalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.BufferedWriter;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("hasRole('AGENCY_ADMIN')")
@RequiredArgsConstructor
public class AnalyticsController {
    private final AnalyticsService analytics;

    @GetMapping("/dashboard")
    public DashboardResponse dashboard() { return analytics.dashboard(); }

    @GetMapping("/gstr1-csv")
    public ResponseEntity<StreamingResponseBody> export(@RequestParam(required = false) String month) {
        YearMonth selected = month(month);
        var invoices = analytics.monthlyInvoices(selected);
        StreamingResponseBody body = output -> {
            var writer = new BufferedWriter(new OutputStreamWriter(output, StandardCharsets.UTF_8));
            writer.write("invoice_number,date,client,gstin,state_code,subtotal,cgst,sgst,igst,grand_total,status\r\n");
            for (var invoice : invoices) {
                writer.write(Arrays.stream(new Object[]{invoice.invoiceNumber(), invoice.issueDate(), invoice.clientName(),
                                invoice.gstin(), invoice.stateCode(), invoice.subtotal(), invoice.cgstAmount(),
                                invoice.sgstAmount(), invoice.igstAmount(), invoice.grandTotal(), invoice.status()})
                        .map(this::csvCell).collect(Collectors.joining(",")));
                writer.write("\r\n");
            }
            writer.flush();
        };
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("gstr1-" + selected + ".csv").build().toString())
                .body(body);
    }

    private YearMonth month(String value) {
        if (value == null) return YearMonth.now(ProposalService.INDIA);
        try {
            if (!value.matches("[0-9]{4}-[0-9]{2}")) throw new DateTimeParseException("Invalid format", value, 0);
            return YearMonth.parse(value);
        } catch (DateTimeParseException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Month must use YYYY-MM");
        }
    }

    private String csvCell(Object value) {
        if (value == null) return "\"\"";
        String text = value.toString();
        String leading = text.stripLeading();
        if (text.startsWith("\t") || text.startsWith("\r") || text.startsWith("\n")
                || (!leading.isEmpty() && "=+-@".indexOf(leading.charAt(0)) >= 0)) text = "'" + text;
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}