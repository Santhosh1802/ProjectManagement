package com.Santhosh1802.ProjectManagement.superadmin.service;

import com.Santhosh1802.ProjectManagement.superadmin.dto.AccessControlPolicyDto;
import com.Santhosh1802.ProjectManagement.superadmin.entity.AccessControlPolicyEntity;
import com.Santhosh1802.ProjectManagement.superadmin.repository.AccessControlPolicyRepository;
import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import com.Santhosh1802.ProjectManagement.workspace.entity.PlanTier;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service("accessPolicyService")
public class AccessPolicyService {

    private final AccessControlPolicyRepository repository;

    public AccessPolicyService(AccessControlPolicyRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public AccessControlPolicyDto getPolicy() {
        return repository.findById(AccessControlPolicyEntity.GLOBAL_ID)
                .map(this::toDto)
                .orElseGet(() -> toDto(AccessControlPolicyEntity.builder().build()));
    }

    @Transactional
    public AccessControlPolicyDto updatePolicy(AccessControlPolicyDto request, Authentication authentication) {
        AccessControlPolicyEntity entity = repository.findById(AccessControlPolicyEntity.GLOBAL_ID)
                .orElseGet(() -> AccessControlPolicyEntity.builder().id(AccessControlPolicyEntity.GLOBAL_ID).build());

        entity.setAllowUserDirectorySearch(request.allowUserDirectorySearch());
        entity.setAllowPersonalWorkspaceProjectMembers(request.allowPersonalWorkspaceProjectMembers());
        entity.setAutoEnrollProjectMembersIntoOrg(request.autoEnrollProjectMembersIntoOrg());
        entity.setOrgAdminCanManageAllProjects(request.orgAdminCanManageAllProjects());
        entity.setOrgMemberCanCreateProjects(request.orgMemberCanCreateProjects());
        entity.setOrgMemberCanCreateChatGroups(request.orgMemberCanCreateChatGroups());
        entity.setProjectManagerCanManageMembers(request.projectManagerCanManageMembers());
        entity.setProjectManagerCanEditProject(request.projectManagerCanEditProject());
        entity.setProjectMemberCanCreateTasks(request.projectMemberCanCreateTasks());
        entity.setProjectMemberCanAssignTasks(request.projectMemberCanAssignTasks());

        entity.setFreeMaxProjects(request.freeMaxProjects());
        entity.setFreeMaxMembers(request.freeMaxMembers());
        entity.setFreeMaxWorkflowRules(request.freeMaxWorkflowRules());
        entity.setProMaxProjects(request.proMaxProjects());
        entity.setProMaxMembers(request.proMaxMembers());
        entity.setProMaxWorkflowRules(request.proMaxWorkflowRules());
        entity.setEnterpriseMaxProjects(request.enterpriseMaxProjects());
        entity.setEnterpriseMaxMembers(request.enterpriseMaxMembers());
        entity.setEnterpriseMaxWorkflowRules(request.enterpriseMaxWorkflowRules());
        entity.setMaxProjectStorageMb(request.maxProjectStorageMb() > 0 ? request.maxProjectStorageMb() : 50);

        entity.setUpdatedByEmail(authentication != null ? authentication.getName() : "superadmin");
        entity.setUpdatedAt(Instant.now());

        return toDto(repository.save(entity));
    }

    @Transactional
    public AccessControlPolicyDto resetToDefaults(Authentication authentication) {
        AccessControlPolicyEntity defaults = AccessControlPolicyEntity.builder()
                .id(AccessControlPolicyEntity.GLOBAL_ID)
                .updatedByEmail(authentication != null ? authentication.getName() : "superadmin")
                .updatedAt(Instant.now())
                .build();
        return toDto(repository.save(defaults));
    }

    /**
     * Used by Spring Security @PreAuthorize on UserService.getUsersBySearch (/api/users/all).
     */
    public boolean canSearchUserDirectory(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return false;
        }
        if (SecurityUtil.isManagerOrAbove(authentication)) {
            return true;
        }
        return getPolicy().allowUserDirectorySearch();
    }

    public int getMaxProjectsForPlan(PlanTier plan) {
        AccessControlPolicyDto p = getPolicy();
        if (plan == null) return p.freeMaxProjects();
        return switch (plan) {
            case FREE -> p.freeMaxProjects();
            case PRO -> p.proMaxProjects();
            case ENTERPRISE -> p.enterpriseMaxProjects();
        };
    }

    public int getMaxMembersForPlan(PlanTier plan) {
        AccessControlPolicyDto p = getPolicy();
        if (plan == null) return p.freeMaxMembers();
        return switch (plan) {
            case FREE -> p.freeMaxMembers();
            case PRO -> p.proMaxMembers();
            case ENTERPRISE -> p.enterpriseMaxMembers();
        };
    }

    public int getMaxWorkflowRulesForPlan(PlanTier plan) {
        AccessControlPolicyDto p = getPolicy();
        if (plan == null) return p.freeMaxWorkflowRules();
        return switch (plan) {
            case FREE -> p.freeMaxWorkflowRules();
            case PRO -> p.proMaxWorkflowRules();
            case ENTERPRISE -> p.enterpriseMaxWorkflowRules();
        };
    }

    private AccessControlPolicyDto toDto(AccessControlPolicyEntity e) {
        return new AccessControlPolicyDto(
                !Boolean.FALSE.equals(e.getAllowUserDirectorySearch()),
                !Boolean.FALSE.equals(e.getAllowPersonalWorkspaceProjectMembers()),
                !Boolean.FALSE.equals(e.getAutoEnrollProjectMembersIntoOrg()),
                !Boolean.FALSE.equals(e.getOrgAdminCanManageAllProjects()),
                !Boolean.FALSE.equals(e.getOrgMemberCanCreateProjects()),
                !Boolean.FALSE.equals(e.getOrgMemberCanCreateChatGroups()),
                !Boolean.FALSE.equals(e.getProjectManagerCanManageMembers()),
                !Boolean.FALSE.equals(e.getProjectManagerCanEditProject()),
                !Boolean.FALSE.equals(e.getProjectMemberCanCreateTasks()),
                Boolean.TRUE.equals(e.getProjectMemberCanAssignTasks()),
                e.getFreeMaxProjects() != null ? e.getFreeMaxProjects() : 3,
                e.getFreeMaxMembers() != null ? e.getFreeMaxMembers() : 5,
                e.getFreeMaxWorkflowRules() != null ? e.getFreeMaxWorkflowRules() : 3,
                e.getProMaxProjects() != null ? e.getProMaxProjects() : 25,
                e.getProMaxMembers() != null ? e.getProMaxMembers() : 50,
                e.getProMaxWorkflowRules() != null ? e.getProMaxWorkflowRules() : 25,
                e.getEnterpriseMaxProjects() != null ? e.getEnterpriseMaxProjects() : -1,
                e.getEnterpriseMaxMembers() != null ? e.getEnterpriseMaxMembers() : -1,
                e.getEnterpriseMaxWorkflowRules() != null ? e.getEnterpriseMaxWorkflowRules() : -1,
                e.getMaxProjectStorageMb() != null && e.getMaxProjectStorageMb() > 0 ? e.getMaxProjectStorageMb() : 50,
                e.getUpdatedByEmail(),
                e.getUpdatedAt() != null ? e.getUpdatedAt() : Instant.now()
        );
    }

    public long getMaxProjectStorageBytes() {
        int mb = getPolicy().maxProjectStorageMb();
        return (long) Math.max(1, mb) * 1024L * 1024L;
    }
}
