package com.Santhosh1802.ProjectManagement.auth.dto.response;

import com.Santhosh1802.ProjectManagement.users.entity.UserRole;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class RegisterUserResponse {
    private UUID id;
    private String firstName;
    private String lastName;
    private String email;
    private UserRole userRole;
    private Boolean isActive;
    private Boolean emailVerified;
    private Instant createdAt;
    private Instant updatedAt;
    private Instant lastLoginAt;
    private String avatarUrl;
    private Boolean mfaEnabled;

    public RegisterUserResponse(
            UUID id,
            String firstName,
            String lastName,
            String email,
            UserRole userRole,
            Boolean isActive,
            Boolean emailVerified,
            Instant createdAt,
            Instant updatedAt,
            Instant lastLoginAt
    ) {
        this(id, firstName, lastName, email, userRole, isActive, emailVerified, createdAt, updatedAt, lastLoginAt, null, false);
    }
}
