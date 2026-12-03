package com.Santhosh1802.ProjectManagement.integrations.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateReminderPolicyRequest {

    private Boolean dueSoonEnabled;

    @Min(value = 1, message = "dueSoonHoursBefore must be between 1 and 168")
    @Max(value = 168, message = "dueSoonHoursBefore must be between 1 and 168")
    private Integer dueSoonHoursBefore;

    private Boolean overdueEscalationEnabled;

    private Boolean dailyDigestEnabled;

    @Min(value = 0, message = "digestHourUtc must be between 0 and 23")
    @Max(value = 23, message = "digestHourUtc must be between 0 and 23")
    private Integer digestHourUtc;
}
