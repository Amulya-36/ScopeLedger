package com.scopeledger.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "invoice_counters")
@Getter
@Setter
public class InvoiceCounter {
    @Id @Column(name = "invoice_year") private Integer year;
    private int lastNumber;
}
