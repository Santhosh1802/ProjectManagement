package com.Santhosh1802.ProjectManagement.tasks.dto.response;

import java.util.UUID;

public record SubtaskAssigneeDto(
        UUID id,
        String firstName,
        String lastName,
        String email
) {
}
