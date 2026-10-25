package com.Santhosh1802.ProjectManagement.workflow.service;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Thread-local context to safeguard against cascading rule execution loops.
 */
public final class WorkflowExecutionContext {

    private static final int MAX_DEPTH = 2;

    private static final ThreadLocal<Integer> DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<Set<UUID>> EXECUTED_RULES = ThreadLocal.withInitial(HashSet::new);

    private WorkflowExecutionContext() {}

    public static boolean canExecute(UUID ruleId) {
        if (DEPTH.get() >= MAX_DEPTH) {
            return false;
        }
        return !EXECUTED_RULES.get().contains(ruleId);
    }

    public static void enter(UUID ruleId) {
        DEPTH.set(DEPTH.get() + 1);
        EXECUTED_RULES.get().add(ruleId);
    }

    public static void exit() {
        int current = DEPTH.get();
        if (current <= 1) {
            DEPTH.remove();
            EXECUTED_RULES.remove();
        } else {
            DEPTH.set(current - 1);
        }
    }

    public static void clear() {
        DEPTH.remove();
        EXECUTED_RULES.remove();
    }
}
