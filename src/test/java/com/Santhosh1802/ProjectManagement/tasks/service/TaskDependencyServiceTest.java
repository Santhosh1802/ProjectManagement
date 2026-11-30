package com.Santhosh1802.ProjectManagement.tasks.service;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.tasks.exception.TaskDependencyValidationException;
import com.Santhosh1802.ProjectManagement.tasks.exception.TaskNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.tasks.dto.request.CreateTaskDependencyRequest;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.TaskDependenciesResponse;
import com.Santhosh1802.ProjectManagement.tasks.dto.response.TaskDependencySummaryDto;
import com.Santhosh1802.ProjectManagement.tasks.entity.DependencyType;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskDependency;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskDependencyRepository;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskPriority;
import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskDependencyServiceTest {

    @Mock
    private TaskDependencyRepository taskDependencyRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private Authentication authentication;

    private TaskDependencyService taskDependencyService;

    private Project testProject;
    private Project otherProject;
    private Task taskA;
    private Task taskB;
    private Task taskC;
    private User testUser;

    @BeforeEach
    void setUp() {
        taskDependencyService = new TaskDependencyService(
                taskDependencyRepository,
                taskRepository,
                projectRepository,
                userRepository,
                eventPublisher
        );

        testUser = new User();
        testUser.setId(UUID.randomUUID());
        testUser.setEmail("developer@example.com");
        testUser.setFirstName("Dev");
        testUser.setLastName("User");

        testProject = new Project();
        testProject.setId(UUID.randomUUID());
        testProject.setName("Main Project");

        otherProject = new Project();
        otherProject.setId(UUID.randomUUID());
        otherProject.setName("Different Project");

        taskA = new Task();
        taskA.setId(UUID.randomUUID());
        taskA.setTitle("Task A");
        taskA.setProject(testProject);
        taskA.setTaskStatus(TaskStatus.TODO);
        taskA.setTaskPriority(TaskPriority.HIGH);

        taskB = new Task();
        taskB.setId(UUID.randomUUID());
        taskB.setTitle("Task B");
        taskB.setProject(testProject);
        taskB.setTaskStatus(TaskStatus.TODO);
        taskB.setTaskPriority(TaskPriority.MEDIUM);

        taskC = new Task();
        taskC.setId(UUID.randomUUID());
        taskC.setTitle("Task C");
        taskC.setProject(testProject);
        taskC.setTaskStatus(TaskStatus.TODO);
        taskC.setTaskPriority(TaskPriority.LOW);
    }

    @Test
    @DisplayName("Successfully creates dependency and publishes domain event")
    void shouldCreateDependencySuccessfully() {
        CreateTaskDependencyRequest request = CreateTaskDependencyRequest.builder()
                .taskId(taskB.getId())
                .dependsOnTaskId(taskA.getId())
                .dependencyType(DependencyType.FINISH_TO_START)
                .build();

        when(taskRepository.findById(taskB.getId())).thenReturn(Optional.of(taskB));
        when(taskRepository.findById(taskA.getId())).thenReturn(Optional.of(taskA));
        when(taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(taskB.getId(), taskA.getId())).thenReturn(false);
        when(taskDependencyRepository.findByProjectId(testProject.getId())).thenReturn(Collections.emptyList());
        when(authentication.getName()).thenReturn(testUser.getEmail());
        when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));

        TaskDependency saved = TaskDependency.builder()
                .id(UUID.randomUUID())
                .task(taskB)
                .dependsOnTask(taskA)
                .project(testProject)
                .dependencyType(DependencyType.FINISH_TO_START)
                .createdBy(testUser)
                .createdAt(Instant.now())
                .build();

        when(taskDependencyRepository.save(any(TaskDependency.class))).thenReturn(saved);

        TaskDependencySummaryDto result = taskDependencyService.createDependency(request, authentication);

        assertThat(result).isNotNull();
        assertThat(result.getTaskId()).isEqualTo(taskA.getId());
        assertThat(result.getTaskTitle()).isEqualTo("Task A");
        verify(taskDependencyRepository).save(any(TaskDependency.class));
        verify(eventPublisher).publishEvent(any());
    }

    @Test
    @DisplayName("Rejects self-dependency")
    void shouldRejectSelfDependency() {
        CreateTaskDependencyRequest request = CreateTaskDependencyRequest.builder()
                .taskId(taskA.getId())
                .dependsOnTaskId(taskA.getId())
                .dependencyType(DependencyType.FINISH_TO_START)
                .build();

        assertThatThrownBy(() -> taskDependencyService.createDependency(request, authentication))
                .isInstanceOf(TaskDependencyValidationException.class)
                .hasMessageContaining("A task cannot depend on itself");
    }

    @Test
    @DisplayName("Rejects cross-project dependencies")
    void shouldRejectCrossProjectDependency() {
        Task crossProjectTask = new Task();
        crossProjectTask.setId(UUID.randomUUID());
        crossProjectTask.setTitle("External Task");
        crossProjectTask.setProject(otherProject);

        CreateTaskDependencyRequest request = CreateTaskDependencyRequest.builder()
                .taskId(taskA.getId())
                .dependsOnTaskId(crossProjectTask.getId())
                .dependencyType(DependencyType.FINISH_TO_START)
                .build();

        when(taskRepository.findById(taskA.getId())).thenReturn(Optional.of(taskA));
        when(taskRepository.findById(crossProjectTask.getId())).thenReturn(Optional.of(crossProjectTask));

        assertThatThrownBy(() -> taskDependencyService.createDependency(request, authentication))
                .isInstanceOf(TaskDependencyValidationException.class)
                .hasMessageContaining("Both tasks must belong to the same project");
    }

    @Test
    @DisplayName("Rejects duplicate dependency edge")
    void shouldRejectDuplicateDependency() {
        CreateTaskDependencyRequest request = CreateTaskDependencyRequest.builder()
                .taskId(taskB.getId())
                .dependsOnTaskId(taskA.getId())
                .dependencyType(DependencyType.FINISH_TO_START)
                .build();

        when(taskRepository.findById(taskB.getId())).thenReturn(Optional.of(taskB));
        when(taskRepository.findById(taskA.getId())).thenReturn(Optional.of(taskA));
        when(taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(taskB.getId(), taskA.getId())).thenReturn(true);

        assertThatThrownBy(() -> taskDependencyService.createDependency(request, authentication))
                .isInstanceOf(TaskDependencyValidationException.class)
                .hasMessageContaining("Duplicate dependency");
    }

    @Test
    @DisplayName("Detects and prevents circular dependencies: A -> B -> C -> A")
    void shouldDetectAndPreventCircularDependency() {
        // Existing graph: A -> B (B depends on A) and B -> C (C depends on B)
        // Attempting to add: C -> A (A depends on C) should be rejected
        TaskDependency dep1 = TaskDependency.builder()
                .id(UUID.randomUUID())
                .task(taskB)
                .dependsOnTask(taskA)
                .project(testProject)
                .build();

        TaskDependency dep2 = TaskDependency.builder()
                .id(UUID.randomUUID())
                .task(taskC)
                .dependsOnTask(taskB)
                .project(testProject)
                .build();

        when(taskRepository.findById(taskA.getId())).thenReturn(Optional.of(taskA));
        when(taskRepository.findById(taskC.getId())).thenReturn(Optional.of(taskC));
        when(taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(taskA.getId(), taskC.getId())).thenReturn(false);
        when(taskDependencyRepository.findByProjectId(testProject.getId())).thenReturn(List.of(dep1, dep2));

        CreateTaskDependencyRequest cycleRequest = CreateTaskDependencyRequest.builder()
                .taskId(taskA.getId())
                .dependsOnTaskId(taskC.getId())
                .dependencyType(DependencyType.FINISH_TO_START)
                .build();

        assertThatThrownBy(() -> taskDependencyService.createDependency(cycleRequest, authentication))
                .isInstanceOf(TaskDependencyValidationException.class)
                .hasMessageContaining("Circular dependency detected");
    }

    @Test
    @DisplayName("Blocks status transition to IN_PROGRESS when prerequisite is not DONE")
    void shouldBlockStatusTransitionWhenPrerequisiteIncomplete() {
        Task prerequisite = new Task();
        prerequisite.setId(UUID.randomUUID());
        prerequisite.setTitle("Prerequisite Task");
        prerequisite.setTaskStatus(TaskStatus.TODO);

        TaskDependency dep = TaskDependency.builder()
                .id(UUID.randomUUID())
                .task(taskB)
                .dependsOnTask(prerequisite)
                .build();

        when(taskDependencyRepository.findByTaskId(taskB.getId())).thenReturn(List.of(dep));

        assertThatThrownBy(() -> taskDependencyService.validateTaskStatusTransition(taskB.getId(), TaskStatus.IN_PROGRESS))
                .isInstanceOf(TaskDependencyValidationException.class)
                .hasMessageContaining("blocked by incomplete prerequisite task");
    }

    @Test
    @DisplayName("Allows status transition to IN_PROGRESS when prerequisite is DONE")
    void shouldAllowStatusTransitionWhenPrerequisiteDone() {
        Task prerequisite = new Task();
        prerequisite.setId(UUID.randomUUID());
        prerequisite.setTitle("Prerequisite Task");
        prerequisite.setTaskStatus(TaskStatus.DONE);

        TaskDependency dep = TaskDependency.builder()
                .id(UUID.randomUUID())
                .task(taskB)
                .dependsOnTask(prerequisite)
                .build();

        when(taskDependencyRepository.findByTaskId(taskB.getId())).thenReturn(List.of(dep));

        assertThatCode(() -> taskDependencyService.validateTaskStatusTransition(taskB.getId(), TaskStatus.IN_PROGRESS))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Correctly marks task as blocked in TaskDependenciesResponse")
    void shouldReturnTaskDependenciesWithBlockedFlag() {
        Task prerequisite = new Task();
        prerequisite.setId(UUID.randomUUID());
        prerequisite.setTitle("Incomplete Prerequisite");
        prerequisite.setTaskStatus(TaskStatus.IN_PROGRESS);

        TaskDependency blockedByDep = TaskDependency.builder()
                .id(UUID.randomUUID())
                .task(taskB)
                .dependsOnTask(prerequisite)
                .dependencyType(DependencyType.BLOCKED_BY)
                .build();

        when(taskRepository.findById(taskB.getId())).thenReturn(Optional.of(taskB));
        when(taskDependencyRepository.findByTaskId(taskB.getId())).thenReturn(List.of(blockedByDep));
        when(taskDependencyRepository.findByDependsOnTaskId(taskB.getId())).thenReturn(Collections.emptyList());

        TaskDependenciesResponse response = taskDependencyService.getTaskDependencies(taskB.getId());

        assertThat(response.isBlocked()).isTrue();
        assertThat(response.getBlockedBy()).hasSize(1);
        assertThat(response.getBlockedBy().get(0).getTaskTitle()).isEqualTo("Incomplete Prerequisite");
    }
}
