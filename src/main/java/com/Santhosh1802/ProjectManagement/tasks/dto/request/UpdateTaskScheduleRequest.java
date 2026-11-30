package com.Santhosh1802.ProjectManagement.tasks.dto.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTaskScheduleRequest {

    private Instant startDate;

    private Boolean clearStartDate;

    private Instant dueDate;

    private Boolean clearDueDate;

    private Boolean milestone;

    private UUID phaseId;

    private Boolean clearPhase;
}
