package com.Santhosh1802.ProjectManagement.workflow;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.notification.repository.NotificationRepository;
import com.Santhosh1802.ProjectManagement.platform.realtime.service.RealtimePushService;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.tasks.service.TaskDependencyService;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskPriority;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import com.Santhosh1802.ProjectManagement.workflow.entity.ExecutionStatus;
import com.Santhosh1802.ProjectManagement.workflow.entity.RuleTriggerType;
import com.Santhosh1802.ProjectManagement.workflow.entity.WorkflowExecutionLog;
import com.Santhosh1802.ProjectManagement.workflow.entity.WorkflowRule;
import com.Santhosh1802.ProjectManagement.workflow.repository.WorkflowExecutionLogRepository;
import com.Santhosh1802.ProjectManagement.workflow.repository.WorkflowRuleRepository;
import com.Santhosh1802.ProjectManagement.workflow.service.WorkflowEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkflowEngineTest {

    @Mock
    private WorkflowRuleRepository workflowRuleRepository;
    @Mock
    private WorkflowExecutionLogRepository executionLogRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private TaskDependencyService taskDependencyService;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private RealtimePushService realtimePushService;

    private ObjectMapper objectMapper;
    private WorkflowEngine workflowEngine;

    private Project testProject;
    private User testUser;
    private Task testTask;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        workflowEngine = new WorkflowEngine(
                workflowRuleRepository,
                executionLogRepository,
                taskRepository,
                userRepository,
                projectMemberRepository,
                taskDependencyService,
                notificationRepository,
                realtimePushService,
                objectMapper
        );

        testUser = new User();
        testUser.setId(UUID.randomUUID());
        testUser.setEmail("developer@example.com");
        testUser.setFirstName("Dev");
        testUser.setLastName("User");

        testProject = new Project();
        testProject.setId(UUID.randomUUID());
        testProject.setName("Phoenix Project");
        testProject.setOwner(testUser);

        testTask = new Task();
        testTask.setId(UUID.randomUUID());
        testTask.setTitle("Implement API endpoint");
        testTask.setProject(testProject);
        testTask.setTaskStatus(TaskStatus.TODO);
        testTask.setTaskPriority(TaskPriority.LOW);
    }

    @Test
    void testConditionEvaluation_MatchingStatusAndPriority() {
        String conditions = "[{\"field\":\"status\",\"operator\":\"EQUALS\",\"value\":\"TODO\"},"
                + "{\"field\":\"priority\",\"operator\":\"EQUALS\",\"value\":\"LOW\"}]";

        boolean matches = workflowEngine.evaluateConditions(conditions, testTask);
        assertTrue(matches);
    }

    @Test
    void testConditionEvaluation_NonMatchingStatus() {
        String conditions = "[{\"field\":\"status\",\"operator\":\"EQUALS\",\"value\":\"DONE\"}]";

        boolean matches = workflowEngine.evaluateConditions(conditions, testTask);
        assertFalse(matches);
    }

    @Test
    void testConditionEvaluation_Unassigned() {
        testTask.setAssignedTo(null);
        String conditions = "[{\"field\":\"assignee\",\"operator\":\"IS_UNASSIGNED\"}]";

        boolean matches = workflowEngine.evaluateConditions(conditions, testTask);
        assertTrue(matches);
    }

    @Test
    void testApplyActions_ChangePriorityAndStatus() throws Exception {
        String actions = "[{\"type\":\"CHANGE_PRIORITY\",\"parameters\":{\"priority\":\"HIGH\"}},"
                + "{\"type\":\"CHANGE_STATUS\",\"parameters\":{\"status\":\"IN_PROGRESS\"}}]";

        List<String> executed = workflowEngine.applyActions(actions, testTask);

        assertEquals(2, executed.size());
        assertEquals(TaskPriority.HIGH, testTask.getTaskPriority());
        assertEquals(TaskStatus.IN_PROGRESS, testTask.getTaskStatus());
        verify(taskDependencyService).validateTaskStatusTransition(testTask.getId(), TaskStatus.IN_PROGRESS);
    }

    @Test
    void testProcessTrigger_ExecutesMatchingRuleAndLogsSuccess() {
        WorkflowRule rule = WorkflowRule.builder()
                .id(UUID.randomUUID())
                .name("Auto-escalate on create")
                .project(testProject)
                .triggerType(RuleTriggerType.TASK_CREATED)
                .conditionsJson("[{\"field\":\"priority\",\"operator\":\"EQUALS\",\"value\":\"LOW\"}]")
                .actionsJson("[{\"type\":\"CHANGE_PRIORITY\",\"parameters\":{\"priority\":\"MEDIUM\"}}]")
                .isEnabled(true)
                .build();

        when(workflowRuleRepository.findByProjectIdAndTriggerTypeAndIsEnabledTrue(testProject.getId(), RuleTriggerType.TASK_CREATED))
                .thenReturn(List.of(rule));
        when(taskRepository.findById(testTask.getId())).thenReturn(Optional.of(testTask));

        workflowEngine.processTrigger(RuleTriggerType.TASK_CREATED, testProject.getId(), testTask.getId());

        assertEquals(TaskPriority.MEDIUM, testTask.getTaskPriority());
        verify(taskRepository).save(testTask);
        verify(workflowRuleRepository).save(rule);

        ArgumentCaptor<WorkflowExecutionLog> logCaptor = ArgumentCaptor.forClass(WorkflowExecutionLog.class);
        verify(executionLogRepository).save(logCaptor.capture());
        assertEquals(ExecutionStatus.SUCCESS, logCaptor.getValue().getStatus());
        assertEquals("Auto-escalate on create", logCaptor.getValue().getRuleName());
    }

    @Test
    void testProcessTrigger_NonMatchingConditionLogsSkipped() {
        WorkflowRule rule = WorkflowRule.builder()
                .id(UUID.randomUUID())
                .name("Auto-complete on status change")
                .project(testProject)
                .triggerType(RuleTriggerType.TASK_STATUS_CHANGED)
                .conditionsJson("[{\"field\":\"status\",\"operator\":\"EQUALS\",\"value\":\"REVIEW\"}]")
                .actionsJson("[{\"type\":\"CHANGE_STATUS\",\"parameters\":{\"status\":\"DONE\"}}]")
                .isEnabled(true)
                .build();

        when(workflowRuleRepository.findByProjectIdAndTriggerTypeAndIsEnabledTrue(testProject.getId(), RuleTriggerType.TASK_STATUS_CHANGED))
                .thenReturn(List.of(rule));
        when(taskRepository.findById(testTask.getId())).thenReturn(Optional.of(testTask));

        workflowEngine.processTrigger(RuleTriggerType.TASK_STATUS_CHANGED, testProject.getId(), testTask.getId());

        verify(taskRepository, never()).save(testTask);

        ArgumentCaptor<WorkflowExecutionLog> logCaptor = ArgumentCaptor.forClass(WorkflowExecutionLog.class);
        verify(executionLogRepository).save(logCaptor.capture());
        assertEquals(ExecutionStatus.SKIPPED, logCaptor.getValue().getStatus());
    }
}
