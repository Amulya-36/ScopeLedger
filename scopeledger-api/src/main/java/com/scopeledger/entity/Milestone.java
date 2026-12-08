package com.scopeledger.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import com.scopeledger.entity.Types.*;

@Entity
@Table(name = "milestones")
@Getter
@Setter
public class Milestone {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) private Project project;
    private String title;
    @Column(columnDefinition = "TEXT") private String description;
    private String deliverableUrl;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal amount;
    private LocalDate dueDate;
    @Enumerated(EnumType.STRING) private MilestoneStatus status = MilestoneStatus.PENDING;
    private boolean billed;
}