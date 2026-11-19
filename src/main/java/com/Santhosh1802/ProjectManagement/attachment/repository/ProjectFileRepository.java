package com.Santhosh1802.ProjectManagement.attachment.repository;

import com.Santhosh1802.ProjectManagement.attachment.entity.ProjectFile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface ProjectFileRepository extends JpaRepository<ProjectFile, UUID> {
    List<ProjectFile> findByProjectIdOrderByCreatedAtDesc(UUID projectId);

    @Query("SELECT COALESCE(SUM(f.fileSize), 0) FROM ProjectFile f WHERE f.project.id = :projectId")
    long sumFileSizeByProjectId(@Param("projectId") UUID projectId);
}
