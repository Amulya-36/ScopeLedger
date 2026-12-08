package com.scopeledger.dto;

import com.scopeledger.entity.Types.*;

public record ClientResponse(Long id, Long userId, String companyName, String contactPerson, String email,
        String phone, String gstin, String stateCode, String billingAddress, LeadStatus leadStatus) {}