package com.scopeledger.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.scopeledger.entity.Invoice;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class InvoicePdfService {
    private final AgencySettings agency;

    public byte[] render(Invoice invoice) {
        var bytes = new ByteArrayOutputStream();
        var document = new Document(PageSize.A4, 48, 48, 54, 54);
        try {
            PdfWriter.getInstance(document, bytes);
            document.open();
            document.add(new Paragraph("TAX INVOICE", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 25, new Color(31, 56, 48))));
            document.add(new Paragraph(invoice.getInvoiceNumber() + "  |  Issued " + invoice.getIssueDate() + "  |  Due " + invoice.getDueDate()));
            document.add(new Paragraph("Status: " + invoice.getStatus()));
            document.add(new Paragraph("Seller: " + agency.getName()));
            document.add(new Paragraph(agency.getAddress()));
            document.add(new Paragraph("Seller GSTIN: " + agency.getGstin()));
            document.add(new Paragraph("Bill to: " + invoice.getBillingCompany()));
            if (invoice.getBillingAddress() != null) document.add(new Paragraph(invoice.getBillingAddress()));
            document.add(new Paragraph("Client GSTIN: " + (invoice.getBillingGstin() == null ? "Unregistered" : invoice.getBillingGstin())));
            document.add(new Paragraph("Place of supply: " + invoice.getPlaceOfSupply()));
            var totals = new PdfPTable(new float[]{3, 2});
            totals.setWidthPercentage(100);
            totals.setSpacingBefore(24);
            row(totals, "Service", invoice.getMilestone() == null ? "IT services" : invoice.getMilestone().getTitle());
            row(totals, "SAC", invoice.getSacCode());
            row(totals, "Taxable subtotal", amount(invoice.getSubtotal()));
            row(totals, "CGST", amount(invoice.getCgstAmount()));
            row(totals, "SGST", amount(invoice.getSgstAmount()));
            row(totals, "IGST", amount(invoice.getIgstAmount()));
            row(totals, "Grand total", amount(invoice.getGrandTotal()));
            document.add(totals);
        } catch (DocumentException ex) {
            throw new IllegalStateException("Could not render invoice PDF", ex);
        } finally {
            document.close();
        }
        return bytes.toByteArray();
    }

    private String amount(BigDecimal value) {
        return "INR " + value.toPlainString();
    }

    private void row(PdfPTable table, String label, String value) {
        var left = new PdfPCell(new Phrase(label));
        var right = new PdfPCell(new Phrase(value));
        left.setPadding(9);
        right.setPadding(9);
        right.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(left);
        table.addCell(right);
    }
}