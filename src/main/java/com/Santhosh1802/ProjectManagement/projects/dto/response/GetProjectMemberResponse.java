package com.Santhosh1802.ProjectManagement.projects.dto.response;
import com.Santhosh1802.ProjectManagement.users.dto.response.GetUserResponse;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectRole;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class GetProjectMemberResponse {
    private UUID id;
    private GetUserResponse user;
    private GetProjectResponse project;
    private ProjectRole projectRole;
    private Instant joinedAt;
}
