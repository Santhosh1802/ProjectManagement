package com.Santhosh1802.ProjectManagement.superadmin.dto;

import com.Santhosh1802.ProjectManagement.users.entity.UserRole;
import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
        @NotNull(message = "User role is required")
        UserRole role
) {
}
