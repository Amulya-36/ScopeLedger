package com.scopeledger.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import com.scopeledger.entity.Types.*;

@Entity
@Table(name = "projects")
@Getter
@Setter
public class Project {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @OneToOne(optional = false) @JoinColumn(unique = true) private Proposal proposal;
    @ManyToOne(optional = false) private Client client;
    private String projectName;
    private LocalDate startDate;
    private LocalDate deadline;
    @Enumerated(EnumType.STRING) private ProjectStatus status = ProjectStatus.IN_PROGRESS;
    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL) @OrderBy("id")
    private List<Milestone> milestones = new ArrayList<>();
}