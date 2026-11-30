package com.Santhosh1802.ProjectManagement.users.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateUserPasswordRequest {

    @NotNull(message = "User id is required")
    private UUID id;

    @NotBlank(message = "Old Password is required")
    @Size(min = 8, max = 100, message = "Old Password must be between 8 and 100 characters")
    private String oldPassword;

    @NotBlank(message = "New Password is required")
    @Size(min = 8, max = 100, message = "New Password must be between 8 and 100 characters")
    private String newPassword;

}
