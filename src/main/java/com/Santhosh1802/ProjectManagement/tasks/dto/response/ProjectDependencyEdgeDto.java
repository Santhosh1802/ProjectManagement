package com.Santhosh1802.ProjectManagement.tasks.dto.response;

import com.Santhosh1802.ProjectManagement.tasks.entity.DependencyType;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProjectDependencyEdgeDto {
    private UUID dependencyId;
    private UUID sourceTaskId;
    private String sourceTaskTitle;
    private UUID targetTaskId;
    private String targetTaskTitle;
    private DependencyType dependencyType;
    private Instant createdAt;
}
