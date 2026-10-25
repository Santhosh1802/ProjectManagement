package com.Santhosh1802.ProjectManagement.tasks.repository;

import com.Santhosh1802.ProjectManagement.tasks.entity.TaskDependency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaskDependencyRepository extends JpaRepository<TaskDependency, UUID> {

    List<TaskDependency> findByTaskId(UUID taskId);

    List<TaskDependency> findByDependsOnTaskId(UUID dependsOnTaskId);

    List<TaskDependency> findByProjectId(UUID projectId);

    boolean existsByTaskIdAndDependsOnTaskId(UUID taskId, UUID dependsOnTaskId);

    Optional<TaskDependency> findByTaskIdAndDependsOnTaskId(UUID taskId, UUID dependsOnTaskId);

    void deleteByTaskIdOrDependsOnTaskId(UUID taskId, UUID dependsOnTaskId);

    @Query("SELECT td FROM TaskDependency td WHERE td.project.id = :projectId")
    List<TaskDependency> findAllDependenciesInProject(@Param("projectId") UUID projectId);

    @Query("SELECT td.dependsOnTask.id FROM TaskDependency td WHERE td.task.id = :taskId")
    List<UUID> findPrerequisiteTaskIdsByTaskId(@Param("taskId") UUID taskId);
}
