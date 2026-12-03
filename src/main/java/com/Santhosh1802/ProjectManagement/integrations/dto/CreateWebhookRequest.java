package com.Santhosh1802.ProjectManagement.integrations.dto;

import com.Santhosh1802.ProjectManagement.integrations.entity.WebhookProvider;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateWebhookRequest {

    @NotBlank(message = "name is required")
    @Size(min = 2, max = 120, message = "name must be between 2 and 120 characters")
    private String name;

    @NotNull(message = "provider is required")
    private WebhookProvider provider = WebhookProvider.CUSTOM;

    @NotBlank(message = "targetUrl is required")
    @Pattern(regexp = "^https?://.+", message = "targetUrl must start with http:// or https://")
    @Size(max = 1000, message = "targetUrl must not exceed 1000 characters")
    private String targetUrl;

    private List<String> eventTypes;

    private Boolean active = Boolean.TRUE;
}
