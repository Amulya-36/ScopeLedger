package com.scopeledger.dto;

import com.scopeledger.entity.Types.*;

public record AuthResponse(String token, Role role, Long userId, String fullName) {}