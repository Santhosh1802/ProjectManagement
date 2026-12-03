package com.Santhosh1802.ProjectManagement.projects.dto.response;
import com.Santhosh1802.ProjectManagement.users.dto.response.GetUserResponse;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectRole;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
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
    private BigDecimal weeklyCapacityHours;
    private BigDecimal hourlyRate;

    public GetProjectMemberResponse(
            UUID id,
            GetUserResponse user,
            GetProjectResponse project,
            ProjectRole projectRole,
            Instant joinedAt
    ) {
        this(id, user, project, projectRole, joinedAt, new BigDecimal("40.00"), null);
    }
}
