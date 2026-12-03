package com.Santhosh1802.ProjectManagement.integrations.dto;

import com.Santhosh1802.ProjectManagement.integrations.entity.WebhookProvider;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UpdateWebhookRequest {

    @Size(min = 2, max = 120, message = "name must be between 2 and 120 characters")
    private String name;

    private WebhookProvider provider;

    @Pattern(regexp = "^https?://.+", message = "targetUrl must start with http:// or https://")
    @Size(max = 1000, message = "targetUrl must not exceed 1000 characters")
    private String targetUrl;

    private List<String> eventTypes;

    private Boolean active;
}
