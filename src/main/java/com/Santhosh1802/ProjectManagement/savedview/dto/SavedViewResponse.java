package com.Santhosh1802.ProjectManagement.savedview.dto;

import com.Santhosh1802.ProjectManagement.savedview.entity.SavedView;
import com.Santhosh1802.ProjectManagement.savedview.entity.ViewTarget;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SavedViewResponse {

    private UUID id;
    private String name;
    private ViewTarget viewTarget;
    private String filtersJson;
    private String sortBy;
    private String sortOrder;
    private boolean isDefault;
    private boolean isShared;
    private UUID projectId;
    private String projectName;
    private UUID ownerId;
    private String ownerName;
    private boolean isOwnedByCurrentUser;
    private Instant createdAt;
    private Instant updatedAt;

    public static SavedViewResponse fromEntity(SavedView view, UUID currentUserId) {
        String ownerName = view.getOwner() != null
                ? (view.getOwner().getFirstName() + " " + view.getOwner().getLastName()).trim()
                : "Unknown";

        String projectName = view.getProject() != null ? view.getProject().getName() : null;
        UUID projectId = view.getProject() != null ? view.getProject().getId() : null;
        boolean isOwner = view.getOwner() != null && view.getOwner().getId().equals(currentUserId);

        return SavedViewResponse.builder()
                .id(view.getId())
                .name(view.getName())
                .viewTarget(view.getViewTarget())
                .filtersJson(view.getFiltersJson())
                .sortBy(view.getSortBy())
                .sortOrder(view.getSortOrder())
                .isDefault(view.isDefault())
                .isShared(view.isShared())
                .projectId(projectId)
                .projectName(projectName)
                .ownerId(view.getOwner() != null ? view.getOwner().getId() : null)
                .ownerName(ownerName)
                .isOwnedByCurrentUser(isOwner)
                .createdAt(view.getCreatedAt())
                .updatedAt(view.getUpdatedAt())
                .build();
    }
}
