package com.scopeledger.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import com.scopeledger.entity.Types.*;

@Entity
@Table(name = "invoices")
@Getter
@Setter
public class Invoice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true) private String invoiceNumber;
    @ManyToOne(optional = false) private Client client;
    @OneToOne @JoinColumn(unique = true) private Milestone milestone;
    private String sacCode = "998314";
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal subtotal;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal cgstAmount;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal sgstAmount;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal igstAmount;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal grandTotal;
    @Column(length = 2) private String placeOfSupply;
    private String billingCompany;
    private String billingGstin;
    @Column(columnDefinition = "TEXT") private String billingAddress;
    @Enumerated(EnumType.STRING) private InvoiceStatus status = InvoiceStatus.UNPAID;
    private LocalDate issueDate;
    private LocalDate paidDate;
    private LocalDate dueDate;
}
