package com.Santhosh1802.ProjectManagement.superadmin.dto;

import com.Santhosh1802.ProjectManagement.users.entity.UserRole;

import java.time.Instant;
import java.util.UUID;

public record SuperAdminUserResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        UserRole userRole,
        Boolean isActive,
        Boolean emailVerified,
        Instant createdAt,
        Instant lastLoginAt
) {
}
