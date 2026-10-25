package com.Santhosh1802.ProjectManagement.search.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalSearchResponse {

    private List<GlobalSearchProjectItem> projects;
    private List<GlobalSearchTaskItem> tasks;
    private List<GlobalSearchMemberItem> members;
    private List<GlobalSearchCommentItem> comments;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GlobalSearchProjectItem {
        private UUID id;
        private String name;
        private String description;
        private String status;
        private String ownerName;
        private Instant dueDate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GlobalSearchTaskItem {
        private UUID id;
        private String title;
        private String description;
        private String status;
        private String priority;
        private UUID projectId;
        private String projectName;
        private String assignedToName;
        private Instant dueDate;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GlobalSearchMemberItem {
        private UUID id;
        private String firstName;
        private String lastName;
        private String email;
        private String role;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GlobalSearchCommentItem {
        private UUID id;
        private String contentSnippet;
        private String authorName;
        private UUID taskId;
        private String taskTitle;
        private UUID projectId;
        private Instant createdAt;
    }
}
