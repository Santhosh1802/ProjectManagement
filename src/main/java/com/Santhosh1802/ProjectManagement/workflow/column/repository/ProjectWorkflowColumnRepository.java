package com.Santhosh1802.ProjectManagement.workflow.column.repository;

import com.Santhosh1802.ProjectManagement.tasks.entity.TaskStatus;
import com.Santhosh1802.ProjectManagement.workflow.column.entity.ProjectWorkflowColumn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProjectWorkflowColumnRepository extends JpaRepository<ProjectWorkflowColumn, UUID> {

    List<ProjectWorkflowColumn> findByProjectIdOrderBySortOrderAscCreatedAtAsc(UUID projectId);

    List<ProjectWorkflowColumn> findByProjectIdAndArchivedFalseOrderBySortOrderAscCreatedAtAsc(UUID projectId);

    Optional<ProjectWorkflowColumn> findByIdAndProjectId(UUID id, UUID projectId);

    boolean existsByProjectId(UUID projectId);

    long countByProjectIdAndArchivedFalse(UUID projectId);

    @Query("SELECT COALESCE(MAX(c.sortOrder), -1) FROM ProjectWorkflowColumn c WHERE c.project.id = :projectId")
    int findMaxSortOrderByProjectId(@Param("projectId") UUID projectId);

    Optional<ProjectWorkflowColumn> findFirstByProjectIdAndStatusCategoryAndArchivedFalseOrderBySortOrderAscCreatedAtAsc(
            UUID projectId,
            TaskStatus statusCategory
    );
}
