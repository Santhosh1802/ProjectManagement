package com.Santhosh1802.ProjectManagement.workflow.entity;

public enum RuleTriggerType {
    TASK_CREATED,
    TASK_STATUS_CHANGED,
    TASK_ASSIGNED,
    TASK_DUE_DATE_CHANGED,
    GIT_BRANCH_CREATED,
    GIT_PR_OPENED,
    GIT_PR_MERGED,
    GIT_CI_FAILED
}
