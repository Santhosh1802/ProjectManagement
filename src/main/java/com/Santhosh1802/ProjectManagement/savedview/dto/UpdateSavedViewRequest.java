package com.Santhosh1802.ProjectManagement.savedview.dto;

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
public class UpdateSavedViewRequest {

    @Size(max = 100, message = "View name cannot exceed 100 characters")
    private String name;

    private String filtersJson;

    @Size(max = 50, message = "sortBy cannot exceed 50 characters")
    private String sortBy;

    @Size(max = 10, message = "sortOrder cannot exceed 10 characters")
    private String sortOrder;

    private Boolean isDefault;

    private Boolean isShared;

    private UUID projectId;
}
