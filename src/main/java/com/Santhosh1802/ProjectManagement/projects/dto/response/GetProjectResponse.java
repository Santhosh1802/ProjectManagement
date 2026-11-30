package com.Santhosh1802.ProjectManagement.projects.dto.response;

import com.Santhosh1802.ProjectManagement.projects.entity.ProjectStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GetProjectResponse {

    private UUID id;
    private String name;
    private String description;
    private ProjectStatus projectStatus;
    private Instant startDate;
    private Instant dueDate;
    private ProjectOwnerResponse owner;
    private Instant createdAt;
    private Instant updatedAt;
    private UUID workspaceId;
    private String workspaceName;

    public GetProjectResponse(
            UUID id,
            String name,
            String description,
            ProjectStatus projectStatus,
            Instant startDate,
            Instant dueDate,
            ProjectOwnerResponse owner,
            Instant createdAt,
            Instant updatedAt
    ) {
        this(id, name, description, projectStatus, startDate, dueDate, owner, createdAt, updatedAt, null, null);
    }
}
