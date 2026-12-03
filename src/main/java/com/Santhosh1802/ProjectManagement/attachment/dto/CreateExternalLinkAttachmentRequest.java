package com.Santhosh1802.ProjectManagement.attachment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateExternalLinkAttachmentRequest {

    @NotBlank(message = "title is required")
    @Size(min = 1, max = 255, message = "title must be between 1 and 255 characters")
    private String title;

    @NotBlank(message = "externalUrl is required")
    @Pattern(regexp = "^https?://.+", message = "externalUrl must start with http:// or https://")
    @Size(max = 1000, message = "externalUrl must not exceed 1000 characters")
    private String externalUrl;

    @Size(max = 40, message = "externalProvider must not exceed 40 characters")
    private String externalProvider = "OTHER";
}
