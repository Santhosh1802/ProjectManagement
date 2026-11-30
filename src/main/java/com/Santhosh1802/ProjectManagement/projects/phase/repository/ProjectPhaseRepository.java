package com.Santhosh1802.ProjectManagement.projects.phase.repository;

import com.Santhosh1802.ProjectManagement.projects.phase.entity.ProjectPhase;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProjectPhaseRepository extends JpaRepository<ProjectPhase, UUID> {

    List<ProjectPhase> findByProjectIdOrderBySortOrderAscStartDateAscCreatedAtAsc(UUID projectId);

    Optional<ProjectPhase> findByIdAndProjectId(UUID id, UUID projectId);

    @Query("SELECT COALESCE(MAX(p.sortOrder), -1) FROM ProjectPhase p WHERE p.project.id = :projectId")
    int findMaxSortOrderByProjectId(@Param("projectId") UUID projectId);

    @Modifying
    @Query("UPDATE Task t SET t.phase = null WHERE t.phase.id = :phaseId")
    void clearTasksPhase(@Param("phaseId") UUID phaseId);
}
