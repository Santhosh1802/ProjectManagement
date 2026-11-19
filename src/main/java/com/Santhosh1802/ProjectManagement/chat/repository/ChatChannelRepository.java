package com.Santhosh1802.ProjectManagement.chat.repository;

import com.Santhosh1802.ProjectManagement.chat.entity.ChatChannel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatChannelRepository extends JpaRepository<ChatChannel, UUID> {
    List<ChatChannel> findByWorkspaceIdOrderByLastMessageAtDesc(UUID workspaceId);
    List<ChatChannel> findByWorkspaceIdAndProjectIdOrderByLastMessageAtDesc(UUID workspaceId, UUID projectId);
    Optional<ChatChannel> findFirstByProjectIdOrderByCreatedAtAsc(UUID projectId);

    @Query("""
        SELECT c FROM ChatChannel c
        WHERE c.workspace.id = :workspaceId
          AND c.channelType = 'DIRECT'
          AND ((c.createdBy.id = :userA AND c.directUser.id = :userB)
            OR (c.createdBy.id = :userB AND c.directUser.id = :userA))
    """)
    Optional<ChatChannel> findDirectChannelBetween(
            @Param("workspaceId") UUID workspaceId,
            @Param("userA") UUID userA,
            @Param("userB") UUID userB
    );
}
