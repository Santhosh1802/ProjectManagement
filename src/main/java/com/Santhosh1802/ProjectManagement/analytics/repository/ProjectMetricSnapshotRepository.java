package com.Santhosh1802.ProjectManagement.analytics.repository;

import com.Santhosh1802.ProjectManagement.analytics.entity.ProjectMetricSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProjectMetricSnapshotRepository extends JpaRepository<ProjectMetricSnapshot, UUID> {

    List<ProjectMetricSnapshot> findByProjectIdAndSnapshotDateBetweenOrderBySnapshotDateAsc(
            UUID projectId,
            LocalDate startDate,
            LocalDate endDate
    );

    Optional<ProjectMetricSnapshot> findByProjectIdAndSnapshotDate(
            UUID projectId,
            LocalDate snapshotDate
    );
}
