package com.Santhosh1802.ProjectManagement.superadmin.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "access_control_policies")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccessControlPolicyEntity {

    public static final String GLOBAL_ID = "GLOBAL_POLICY";

    @Id
    @Column(length = 64)
    @Builder.Default
    private String id = GLOBAL_ID;

    // Directory & Member Enrollment Policies
    @Column(name = "allow_user_directory_search", columnDefinition = "boolean default true")
    @Builder.Default
    private Boolean allowUserDirectorySearch = true;

    @Column(name = "allow_personal_ws_project_members", columnDefinition = "boolean default true")
    @Builder.Default
    private Boolean allowPersonalWorkspaceProjectMembers = true;

    @Column(name = "auto_enroll_project_members_org", columnDefinition = "boolean default true")
    @Builder.Default
    private Boolean autoEnrollProjectMembersIntoOrg = true;

    // Organization Workspace Role Policies
    @Column(name = "org_admin_manage_all_projects", columnDefinition = "boolean default true")
    @Builder.Default
    private Boolean orgAdminCanManageAllProjects = true;

    @Column(name = "org_member_create_projects", columnDefinition = "boolean default true")
    @Builder.Default
    private Boolean orgMemberCanCreateProjects = true;

    @Column(name = "org_member_create_chat_groups", columnDefinition = "boolean default true")
    @Builder.Default
    private Boolean orgMemberCanCreateChatGroups = true;

    // Project Role Policies
    @Column(name = "project_manager_manage_members", columnDefinition = "boolean default true")
    @Builder.Default
    private Boolean projectManagerCanManageMembers = true;

    @Column(name = "project_manager_edit_project", columnDefinition = "boolean default true")
    @Builder.Default
    private Boolean projectManagerCanEditProject = true;

    @Column(name = "project_member_create_tasks", columnDefinition = "boolean default true")
    @Builder.Default
    private Boolean projectMemberCanCreateTasks = true;

    @Column(name = "project_member_assign_tasks", columnDefinition = "boolean default false")
    @Builder.Default
    private Boolean projectMemberCanAssignTasks = false;

    // Centralized Plan Quotas (FREE / PRO / ENTERPRISE)
    @Column(name = "free_max_projects", columnDefinition = "integer default 3")
    @Builder.Default
    private Integer freeMaxProjects = 3;

    @Column(name = "free_max_members", columnDefinition = "integer default 5")
    @Builder.Default
    private Integer freeMaxMembers = 5;

    @Column(name = "free_max_workflow_rules", columnDefinition = "integer default 3")
    @Builder.Default
    private Integer freeMaxWorkflowRules = 3;

    @Column(name = "pro_max_projects", columnDefinition = "integer default 25")
    @Builder.Default
    private Integer proMaxProjects = 25;

    @Column(name = "pro_max_members", columnDefinition = "integer default 50")
    @Builder.Default
    private Integer proMaxMembers = 50;

    @Column(name = "pro_max_workflow_rules", columnDefinition = "integer default 25")
    @Builder.Default
    private Integer proMaxWorkflowRules = 25;

    @Column(name = "enterprise_max_projects", columnDefinition = "integer default -1")
    @Builder.Default
    private Integer enterpriseMaxProjects = -1;

    @Column(name = "enterprise_max_members", columnDefinition = "integer default -1")
    @Builder.Default
    private Integer enterpriseMaxMembers = -1;

    @Column(name = "enterprise_max_workflow_rules", columnDefinition = "integer default -1")
    @Builder.Default
    private Integer enterpriseMaxWorkflowRules = -1;

    @Column(name = "max_project_storage_mb", columnDefinition = "integer default 50")
    @Builder.Default
    private Integer maxProjectStorageMb = 50;

    @Column(name = "updated_by_email", length = 180)
    private String updatedByEmail;

    @Column(name = "updated_at")
    @Builder.Default
    private Instant updatedAt = Instant.now();
}
