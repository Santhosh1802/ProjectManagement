package com.Santhosh1802.ProjectManagement.workspace.repository;

import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkspaceRepository extends JpaRepository<Workspace, UUID> {

    Optional<Workspace> findByOwnerIdAndWorkspaceType(UUID ownerId, WorkspaceType workspaceType);

    @Query("""
        SELECT DISTINCT w FROM Workspace w
        LEFT JOIN w.members m
        WHERE (w.owner.id = :userId OR (m.user.id = :userId AND m.status = 'ACTIVE'))
        AND w.status = 'ACTIVE'
        ORDER BY w.createdAt ASC
    """)
    List<Workspace> findAccessibleWorkspacesByUserId(@Param("userId") UUID userId);

    @Query("""
        SELECT COUNT(p) FROM Project p WHERE p.workspace.id = :workspaceId
    """)
    long countProjectsByWorkspaceId(@Param("workspaceId") UUID workspaceId);
}
