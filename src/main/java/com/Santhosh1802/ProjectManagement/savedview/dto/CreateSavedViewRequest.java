package com.Santhosh1802.ProjectManagement.savedview.dto;

import com.Santhosh1802.ProjectManagement.savedview.entity.ViewTarget;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateSavedViewRequest {

    @NotBlank(message = "View name is required")
    @Size(max = 100, message = "View name cannot exceed 100 characters")
    private String name;

    @NotNull(message = "View target is required")
    private ViewTarget viewTarget;

    @NotBlank(message = "Filter criteria is required")
    private String filtersJson;

    @Size(max = 50, message = "sortBy cannot exceed 50 characters")
    private String sortBy;

    @Size(max = 10, message = "sortOrder cannot exceed 10 characters")
    private String sortOrder;

    private Boolean isDefault;

    private Boolean isShared;

    private UUID projectId;
}
