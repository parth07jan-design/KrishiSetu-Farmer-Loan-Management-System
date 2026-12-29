package com.krishisetu.backend.security;

import com.krishisetu.backend.entity.Role;

public record CurrentUser(Long id, String email, String fullName, Role role) {}
