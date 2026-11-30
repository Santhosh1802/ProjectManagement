package com.Santhosh1802.ProjectManagement.projects.dto.request.member;

import com.Santhosh1802.ProjectManagement.projects.entity.ProjectRole;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateProjectMemberRoleRequest {
    @NotNull(message = "id is required")
    private UUID id;
    @NotNull(message = "role is required")
    private ProjectRole projectRole;
}
