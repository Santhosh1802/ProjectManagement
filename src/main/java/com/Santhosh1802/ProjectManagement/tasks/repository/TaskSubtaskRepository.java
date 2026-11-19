package com.Santhosh1802.ProjectManagement.tasks.repository;

import com.Santhosh1802.ProjectManagement.tasks.entity.TaskSubtask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface TaskSubtaskRepository extends JpaRepository<TaskSubtask, UUID> {

    List<TaskSubtask> findByTaskIdOrderBySortOrderAscCreatedAtAsc(UUID taskId);

    long countByTaskId(UUID taskId);

    long countByTaskIdAndCompletedTrue(UUID taskId);

    @Query("SELECT COALESCE(MAX(s.sortOrder), -1) FROM TaskSubtask s WHERE s.task.id = :taskId")
    int findMaxSortOrderByTaskId(@Param("taskId") UUID taskId);

    @Query("SELECT s.task.id, COUNT(s), SUM(CASE WHEN s.completed = true THEN 1L ELSE 0L END) FROM TaskSubtask s WHERE s.task.id IN :taskIds GROUP BY s.task.id")
    List<Object[]> summarizeByTaskIds(@Param("taskIds") Collection<UUID> taskIds);
}
