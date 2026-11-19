package com.Santhosh1802.ProjectManagement.workspace.entity;

/**
 * Subscription plan tiers governing tenant resource quotas.
 * A limit of -1 indicates unlimited resources for that dimension.
 */
public enum PlanTier {
    FREE(5, 5, 3),
    PRO(50, 50, 25),
    ENTERPRISE(-1, -1, -1);

    private final int maxProjects;
    private final int maxMembers;
    private final int maxWorkflowRules;

    PlanTier(int maxProjects, int maxMembers, int maxWorkflowRules) {
        this.maxProjects = maxProjects;
        this.maxMembers = maxMembers;
        this.maxWorkflowRules = maxWorkflowRules;
    }

    public int getMaxProjects() {
        return maxProjects;
    }

    public int getMaxMembers() {
        return maxMembers;
    }

    public int getMaxWorkflowRules() {
        return maxWorkflowRules;
    }

    public boolean isProjectsUnlimited() {
        return maxProjects < 0;
    }

    public boolean isMembersUnlimited() {
        return maxMembers < 0;
    }

    public boolean isWorkflowRulesUnlimited() {
        return maxWorkflowRules < 0;
    }
}
