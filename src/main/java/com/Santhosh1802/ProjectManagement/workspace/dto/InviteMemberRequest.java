package com.Santhosh1802.ProjectManagement.workspace.dto;

import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InviteMemberRequest {

    @NotBlank(message = "Invited email is required")
    @Email(message = "Invited email must be a valid email address")
    private String email;

    @NotNull(message = "Role is required")
    private WorkspaceRole role;
}
