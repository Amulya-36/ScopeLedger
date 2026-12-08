package com.scopeledger.service;

import com.scopeledger.entity.Types.InvoiceStatus;
import com.scopeledger.repository.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;

import static com.scopeledger.service.ProposalService.INDIA;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvoiceReminderScheduler {
    private final InvoiceRepository invoices;
    private final TransactionTemplate transactions;
    private final ObjectProvider<JavaMailSender> sender;
    private final AgencySettings agency;
    private final Environment environment;

    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Kolkata")
    public void remind() {
        var today = LocalDate.now(INDIA);
        var candidates = invoices.findAllByStatusAndDueDateBefore(InvoiceStatus.UNPAID, today);
        for (var candidate : candidates) {
            var reminder = transactions.execute(transaction -> invoices.lockById(candidate.getId())
                    .filter(invoice -> invoice.getStatus() == InvoiceStatus.UNPAID && invoice.getDueDate().isBefore(today))
                    .map(invoice -> {
                        invoice.setStatus(InvoiceStatus.OVERDUE);
                        return new Reminder(invoice.getInvoiceNumber(), invoice.getClient().getUser().getEmail());
                    }).orElse(null));
            if (reminder != null) send(reminder);
        }
    }

    private void send(Reminder reminder) {
        var mail = sender.getIfAvailable();
        if (mail == null || environment.getProperty("spring.mail.host", "").isBlank()) {
            log.info("Invoice {} became overdue. SMTP is unconfigured.", reminder.number());
            return;
        }
        var message = new SimpleMailMessage();
        message.setFrom(agency.getReminderFrom());
        message.setTo(reminder.email());
        message.setSubject("Payment reminder for " + reminder.number());
        message.setText("Invoice " + reminder.number() + " is overdue. Sign in to ScopeLedger to view the invoice.");
        try {
            mail.send(message);
        } catch (RuntimeException ex) {
            log.warn("Could not send the overdue reminder for {}", reminder.number(), ex);
        }
    }

    private record Reminder(String number, String email) {}
}
