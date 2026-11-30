package com.Santhosh1802.ProjectManagement.projects.phase.dto.request;

import com.Santhosh1802.ProjectManagement.projects.phase.entity.PhaseStatus;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdatePhaseRequest {

    @Size(min = 1, max = 120, message = "Phase name must be between 1 and 120 characters")
    private String name;

    @Size(max = 500, message = "Description must be 500 characters or less")
    private String description;

    private PhaseStatus status;

    @Size(max = 32, message = "Color must be 32 characters or less")
    private String color;

    private Instant startDate;

    private Boolean clearStartDate;

    private Instant endDate;

    private Boolean clearEndDate;

    private Integer sortOrder;
}
