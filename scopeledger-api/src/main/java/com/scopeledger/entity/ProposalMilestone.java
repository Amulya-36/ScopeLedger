package com.scopeledger.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Entity
@Table(name = "proposal_milestones")
@Getter
@Setter
public class ProposalMilestone {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) private Proposal proposal;
    private String title;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal percentageSplit;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal amount;
    private int sortOrder;
}