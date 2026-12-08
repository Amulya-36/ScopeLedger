package com.scopeledger.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import com.scopeledger.entity.Types.*;

@Entity
@Table(name = "proposals")
@Getter
@Setter
public class Proposal {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) private Client client;
    private String title;
    @Column(columnDefinition = "TEXT") private String rawRequirementNotes;
    @Column(columnDefinition = "TEXT") private String aiGeneratedScope;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal estimatedAmount;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal gstRate;
    @Enumerated(EnumType.STRING) private ProposalStatus status = ProposalStatus.DRAFT;
    private LocalDate validUntil;
    @Column(nullable = false, columnDefinition = "integer default 30") private int estimatedDays = 30;
    private Instant createdAt = Instant.now();
    @OneToMany(mappedBy = "proposal", cascade = CascadeType.ALL) @OrderBy("sortOrder")
    private List<ProposalMilestone> milestones = new ArrayList<>();
}
