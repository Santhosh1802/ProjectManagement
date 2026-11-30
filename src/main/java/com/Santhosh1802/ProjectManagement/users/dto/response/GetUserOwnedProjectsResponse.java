package com.Santhosh1802.ProjectManagement.users.dto.response;

import com.Santhosh1802.ProjectManagement.projects.dto.response.GetProjectResponse;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.UUID;

@Data
@AllArgsConstructor
public class GetUserOwnedProjectsResponse {
    private UUID id;
    private List<GetProjectResponse> ownedProjects;
}
