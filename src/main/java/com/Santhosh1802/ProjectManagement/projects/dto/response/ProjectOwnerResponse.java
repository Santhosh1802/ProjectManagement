package com.Santhosh1802.ProjectManagement.projects.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProjectOwnerResponse {

    private UUID id;
    private String firstName;
    private String lastName;
    private String email;
}
