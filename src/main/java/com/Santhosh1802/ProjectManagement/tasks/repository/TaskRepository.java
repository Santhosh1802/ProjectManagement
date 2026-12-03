package com.Santhosh1802.ProjectManagement.tasks.repository;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID>,
                org.springframework.data.jpa.repository.JpaSpecificationExecutor<Task> {

        Page<Task> findByProject(Project project, Pageable pageable);

        Page<Task> findByProjectAndAssignedTo(Project project, User assignedTo, Pageable pageable);

        Page<Task> findByAssignedTo(User assignedTo, Pageable pageable);

        @org.springframework.data.jpa.repository.Query("SELECT DISTINCT t FROM Task t LEFT JOIN t.assignees a WHERE t.assignedTo = :user OR a = :user")
        Page<Task> findByAnyAssignee(@org.springframework.data.repository.query.Param("user") User user,
                        Pageable pageable);

        @org.springframework.data.jpa.repository.Query("SELECT DISTINCT t FROM Task t LEFT JOIN t.assignees a WHERE t.project = :project AND (t.assignedTo = :user OR a = :user)")
        Page<Task> findByProjectAndAnyAssignee(
                        @org.springframework.data.repository.query.Param("project") Project project,
                        @org.springframework.data.repository.query.Param("user") User user,
                        Pageable pageable);

        @org.springframework.data.jpa.repository.Query("SELECT COUNT(t) > 0 FROM Task t LEFT JOIN t.assignees a WHERE t.id = :taskId AND (LOWER(t.assignedTo.email) = LOWER(:email) OR LOWER(a.email) = LOWER(:email))")
        boolean isUserAssignedToTask(
                        @org.springframework.data.repository.query.Param("taskId") UUID taskId,
                        @org.springframework.data.repository.query.Param("email") String email);

        @org.springframework.data.jpa.repository.Query("SELECT t.phase.id, COUNT(t), SUM(CASE WHEN t.taskStatus = com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus.DONE THEN 1 ELSE 0 END) FROM Task t WHERE t.phase.id IN :phaseIds GROUP BY t.phase.id")
        List<Object[]> summarizeByPhaseIds(
                        @org.springframework.data.repository.query.Param("phaseIds") List<UUID> phaseIds);

        @org.springframework.data.jpa.repository.Query("SELECT t.workflowColumn.id, COUNT(t) FROM Task t WHERE t.workflowColumn.id IN :columnIds GROUP BY t.workflowColumn.id")
        List<Object[]> countTasksByWorkflowColumnIds(
                        @org.springframework.data.repository.query.Param("columnIds") java.util.Collection<UUID> columnIds);

        @org.springframework.data.jpa.repository.Query("SELECT t.taskStatus, COUNT(t) FROM Task t WHERE t.project.id = :projectId AND t.workflowColumn IS NULL GROUP BY t.taskStatus")
        List<Object[]> countUnmappedTasksByStatusForProject(
                        @org.springframework.data.repository.query.Param("projectId") UUID projectId);

        @org.springframework.data.jpa.repository.Query("SELECT COUNT(t) FROM Task t WHERE t.workflowColumn.id = :columnId")
        long countByWorkflowColumnId(
                        @org.springframework.data.repository.query.Param("columnId") UUID columnId);

        @org.springframework.data.jpa.repository.Modifying
        @org.springframework.data.jpa.repository.Query("UPDATE Task t SET t.workflowColumn = :targetColumn, t.taskStatus = :targetStatus WHERE t.workflowColumn.id = :sourceColumnId")
        int reassignColumnTasks(
                        @org.springframework.data.repository.query.Param("sourceColumnId") UUID sourceColumnId,
                        @org.springframework.data.repository.query.Param("targetColumn") com.Santhosh1802.ProjectManagement.workflow.column.entity.ProjectWorkflowColumn targetColumn,
                        @org.springframework.data.repository.query.Param("targetStatus") com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus targetStatus);

        @org.springframework.data.jpa.repository.Modifying
        @org.springframework.data.jpa.repository.Query("UPDATE Task t SET t.taskStatus = :targetStatus WHERE t.workflowColumn.id = :columnId")
        int syncColumnTasksStatus(
                        @org.springframework.data.repository.query.Param("columnId") UUID columnId,
                        @org.springframework.data.repository.query.Param("targetStatus") com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus targetStatus);

        @org.springframework.data.jpa.repository.Modifying
        @org.springframework.data.jpa.repository.Query("UPDATE Task t SET t.workflowColumn = :column WHERE t.project.id = :projectId AND t.workflowColumn IS NULL AND t.taskStatus = :status")
        int backfillTasksForStatus(
                        @org.springframework.data.repository.query.Param("projectId") UUID projectId,
                        @org.springframework.data.repository.query.Param("status") com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus status,
                        @org.springframework.data.repository.query.Param("column") com.Santhosh1802.ProjectManagement.workflow.column.entity.ProjectWorkflowColumn column);

        Page<Task> findByCreatedBy(User createdBy, Pageable pageable);

        List<Task> findByProjectId(UUID projectId);

        List<Task> findByProjectIdIn(java.util.Collection<UUID> projectIds);

        @org.springframework.data.jpa.repository.Query("SELECT t.taskStatus, COUNT(t) FROM Task t WHERE t.project.id IN :projectIds GROUP BY t.taskStatus")
        List<Object[]> countTasksByStatusForProjects(
                        @org.springframework.data.repository.query.Param("projectIds") java.util.Collection<UUID> projectIds);

        @org.springframework.data.jpa.repository.Query("SELECT t.taskPriority, COUNT(t) FROM Task t WHERE t.project.id IN :projectIds GROUP BY t.taskPriority")
        List<Object[]> countTasksByPriorityForProjects(
                        @org.springframework.data.repository.query.Param("projectIds") java.util.Collection<UUID> projectIds);

        @org.springframework.data.jpa.repository.Query("SELECT t.taskStatus, COUNT(t) FROM Task t WHERE t.project.id = :projectId GROUP BY t.taskStatus")
        List<Object[]> countTasksByStatusForProject(
                        @org.springframework.data.repository.query.Param("projectId") UUID projectId);

        @org.springframework.data.jpa.repository.Query("SELECT t.taskPriority, COUNT(t) FROM Task t WHERE t.project.id = :projectId GROUP BY t.taskPriority")
        List<Object[]> countTasksByPriorityForProject(
                        @org.springframework.data.repository.query.Param("projectId") UUID projectId);

        @org.springframework.data.jpa.repository.Query("SELECT t FROM Task t WHERE t.project.id IN :projectIds AND t.dueDate IS NOT NULL AND t.dueDate < :now AND t.taskStatus NOT IN ('DONE', 'CANCELLED') ORDER BY t.dueDate ASC")
        List<Task> findOverdueTasksForProjects(
                        @org.springframework.data.repository.query.Param("projectIds") java.util.Collection<UUID> projectIds,
                        @org.springframework.data.repository.query.Param("now") java.time.Instant now,
                        Pageable pageable);

        @org.springframework.data.jpa.repository.Query("SELECT t FROM Task t WHERE t.project.id IN :projectIds AND t.dueDate IS NOT NULL AND t.dueDate >= :now AND t.taskStatus NOT IN ('DONE', 'CANCELLED') ORDER BY t.dueDate ASC")
        List<Task> findUpcomingTasksForProjects(
                        @org.springframework.data.repository.query.Param("projectIds") java.util.Collection<UUID> projectIds,
                        @org.springframework.data.repository.query.Param("now") java.time.Instant now,
                        Pageable pageable);

        @org.springframework.data.jpa.repository.Query("SELECT t FROM Task t WHERE t.project.id = :projectId AND t.dueDate IS NOT NULL AND t.dueDate < :now AND t.taskStatus NOT IN ('DONE', 'CANCELLED') ORDER BY t.dueDate ASC")
        List<Task> findOverdueTasksForProject(
                        @org.springframework.data.repository.query.Param("projectId") UUID projectId,
                        @org.springframework.data.repository.query.Param("now") java.time.Instant now);

        @org.springframework.data.jpa.repository.Query("SELECT t FROM Task t WHERE t.project.id = :projectId AND t.dueDate IS NOT NULL AND t.dueDate >= :now AND t.taskStatus NOT IN ('DONE', 'CANCELLED') ORDER BY t.dueDate ASC")
        List<Task> findUpcomingTasksForProject(
                        @org.springframework.data.repository.query.Param("projectId") UUID projectId,
                        @org.springframework.data.repository.query.Param("now") java.time.Instant now,
                        Pageable pageable);

        @org.springframework.data.jpa.repository.Query("""
                        SELECT t FROM Task t
                        WHERE t.project.id IN :projectIds
                          AND (
                              LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                              OR LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
                          )
                        ORDER BY t.updatedAt DESC
                        """)
        Page<Task> searchTasksInProjects(
                        @org.springframework.data.repository.query.Param("projectIds") java.util.Collection<UUID> projectIds,
                        @org.springframework.data.repository.query.Param("keyword") String keyword,
                        Pageable pageable);
        @org.springframework.data.jpa.repository.Query("""
                        SELECT t.assignedTo.id,
                               COUNT(t),
                               COALESCE(SUM(t.estimatedHours), 0)
                        FROM Task t
                        WHERE t.project.id = :projectId
                          AND t.assignedTo IS NOT NULL
                          AND t.taskStatus NOT IN (
                              com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus.DONE,
                              com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus.CANCELLED
                          )
                        GROUP BY t.assignedTo.id
                        """)
        List<Object[]> summarizeOpenTaskWorkloadByProject(
                        @org.springframework.data.repository.query.Param("projectId") UUID projectId);
}
