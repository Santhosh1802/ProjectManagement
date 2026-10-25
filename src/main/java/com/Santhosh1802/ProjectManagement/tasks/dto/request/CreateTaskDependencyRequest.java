package com.Santhosh1802.ProjectManagement.tasks.dto.request;

import com.Santhosh1802.ProjectManagement.tasks.entity.DependencyType;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateTaskDependencyRequest {

    @NotNull(message = "Task ID is required")
    private UUID taskId;

    @NotNull(message = "Depends on task ID is required")
    private UUID dependsOnTaskId;

    @NotNull(message = "Dependency type is required")
    private DependencyType dependencyType;
}
