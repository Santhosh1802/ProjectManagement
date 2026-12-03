package com.Santhosh1802.ProjectManagement.vibecoding.authorization;

import com.Santhosh1802.ProjectManagement.gitops.authorization.GitOpsAuthorization;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component("vibeCodingAuthorization")
public class VibeCodingAuthorization {

    private final GitOpsAuthorization gitOpsAuthorization;

    public VibeCodingAuthorization(GitOpsAuthorization gitOpsAuthorization) {
        this.gitOpsAuthorization = gitOpsAuthorization;
    }

    public boolean canViewProjectAi(UUID projectId, Authentication authentication) {
        return gitOpsAuthorization.canViewProjectGit(projectId, authentication);
    }

    public boolean canManageProjectAi(UUID projectId, Authentication authentication) {
        return gitOpsAuthorization.canManageProjectGit(projectId, authentication);
    }

    public boolean canAccessTaskAi(UUID taskId, Authentication authentication) {
        return gitOpsAuthorization.canAccessTaskGit(taskId, authentication);
    }
}
