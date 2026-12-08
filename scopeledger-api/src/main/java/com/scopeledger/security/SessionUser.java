package com.scopeledger.security;

import com.scopeledger.entity.Types.Role;

public record SessionUser(Long userId, String email, Role role) {}