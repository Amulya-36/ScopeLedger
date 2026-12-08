package com.scopeledger.controller;

import com.scopeledger.dto.*;
import com.scopeledger.service.*;
import com.scopeledger.security.SessionUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BillingController {
    private final BillingService billing;

    @PatchMapping("/milestones/{id}/complete")
    @PreAuthorize("hasRole('AGENCY_ADMIN')")
    public InvoiceResponse complete(@PathVariable Long id) { return billing.complete(id); }

    @GetMapping("/invoices")
    @PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'CLIENT')")
    public List<InvoiceResponse> list(@AuthenticationPrincipal SessionUser actor) { return billing.list(actor); }

    @GetMapping("/invoices/{id}/pdf")
    @PreAuthorize("hasAnyRole('AGENCY_ADMIN', 'CLIENT')")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id, @AuthenticationPrincipal SessionUser actor) {
        var file = billing.download(id, actor);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.filename()).build().toString())
                .body(file.data());
    }

    @PatchMapping("/invoices/{id}/mark-paid")
    @PreAuthorize("hasRole('AGENCY_ADMIN')")
    public InvoiceResponse markPaid(@PathVariable Long id) { return billing.markPaid(id); }
}