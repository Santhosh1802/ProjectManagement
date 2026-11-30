package com.Santhosh1802.ProjectManagement.users.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DeleteUserRequest {
    @NotNull(message = "user id is required")
    private UUID id;
}
