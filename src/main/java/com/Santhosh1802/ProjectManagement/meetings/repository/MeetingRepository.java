package com.Santhosh1802.ProjectManagement.meetings.repository;

import com.Santhosh1802.ProjectManagement.meetings.entity.Meeting;
import com.Santhosh1802.ProjectManagement.meetings.entity.MeetingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeetingRepository extends JpaRepository<Meeting, UUID> {

    List<Meeting> findByWorkspaceIdOrderByCreatedAtDesc(UUID workspaceId);

    List<Meeting> findByWorkspaceIdAndStatusOrderByCreatedAtDesc(UUID workspaceId, MeetingStatus status);

    List<Meeting> findByWorkspaceIdAndProjectIdOrderByCreatedAtDesc(UUID workspaceId, UUID projectId);

    List<Meeting> findByWorkspaceIdAndChatChannelIdOrderByCreatedAtDesc(UUID workspaceId, UUID chatChannelId);

    Optional<Meeting> findByJoinCodeIgnoreCase(String joinCode);

    Optional<Meeting> findByIdAndWorkspaceId(UUID id, UUID workspaceId);
}
