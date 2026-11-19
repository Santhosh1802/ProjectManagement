package com.Santhosh1802.ProjectManagement.whiteboard.repository;

import com.Santhosh1802.ProjectManagement.whiteboard.entity.Whiteboard;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WhiteboardRepository extends JpaRepository<Whiteboard, UUID> {
    List<Whiteboard> findByWorkspaceIdOrderByUpdatedAtDesc(UUID workspaceId);
    List<Whiteboard> findByWorkspaceIdAndProjectIdOrderByUpdatedAtDesc(UUID workspaceId, UUID projectId);
}
