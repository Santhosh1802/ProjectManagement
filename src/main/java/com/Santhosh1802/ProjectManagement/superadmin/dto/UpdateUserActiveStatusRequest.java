package com.Santhosh1802.ProjectManagement.superadmin.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateUserActiveStatusRequest(
        @NotNull(message = "Active status is required")
        Boolean isActive
) {
}
