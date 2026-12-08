package com.scopeledger.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import com.scopeledger.entity.Types.*;

@Entity
@Table(name = "clients")
@Getter
@Setter
public class Client {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @OneToOne(optional = false) @JoinColumn(unique = true) private User user;
    private String companyName;
    private String contactPerson;
    private String phone;
    @Column(length = 15) private String gstin;
    @Column(length = 2) private String stateCode = "36";
    @Column(columnDefinition = "TEXT") private String billingAddress;
    @Enumerated(EnumType.STRING) private LeadStatus leadStatus = LeadStatus.NEW_LEAD;
}