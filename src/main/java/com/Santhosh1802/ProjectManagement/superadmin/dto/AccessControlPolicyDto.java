package com.Santhosh1802.ProjectManagement.superadmin.dto;

import java.time.Instant;

public record AccessControlPolicyDto(
        boolean allowUserDirectorySearch,
        boolean allowPersonalWorkspaceProjectMembers,
        boolean autoEnrollProjectMembersIntoOrg,
        boolean orgAdminCanManageAllProjects,
        boolean orgMemberCanCreateProjects,
        boolean orgMemberCanCreateChatGroups,
        boolean projectManagerCanManageMembers,
        boolean projectManagerCanEditProject,
        boolean projectMemberCanCreateTasks,
        boolean projectMemberCanAssignTasks,
        int freeMaxProjects,
        int freeMaxMembers,
        int freeMaxWorkflowRules,
        int proMaxProjects,
        int proMaxMembers,
        int proMaxWorkflowRules,
        int enterpriseMaxProjects,
        int enterpriseMaxMembers,
        int enterpriseMaxWorkflowRules,
        int maxProjectStorageMb,
        String updatedByEmail,
        Instant updatedAt
) {
}
