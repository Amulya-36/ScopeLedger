package com.scopeledger.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Component
@ConfigurationProperties("agency")
@Getter
@Setter
public class AgencySettings {
    private String name;
    private String gstin;
    private String stateCode;
    private String address;
    private BigDecimal gstRate;
    private String reminderFrom;
    private boolean signupEnabled;
}