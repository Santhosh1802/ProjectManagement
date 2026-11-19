package com.Santhosh1802.ProjectManagement.chat.repository;

import com.Santhosh1802.ProjectManagement.chat.entity.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {
    List<ChatMessage> findByChannelIdOrderByCreatedAtAsc(UUID channelId);
    Page<ChatMessage> findByChannelIdOrderByCreatedAtDesc(UUID channelId, Pageable pageable);
    Page<ChatMessage> findByChannelIdAndCreatedAtBeforeOrderByCreatedAtDesc(
            UUID channelId,
            Instant before,
            Pageable pageable
    );
    Optional<ChatMessage> findTopByChannelIdOrderByCreatedAtDesc(UUID channelId);
    long countByChannelId(UUID channelId);

    @Query("""
        SELECT m FROM ChatMessage m
        WHERE m.channel.id = :channelId
          AND (
            LOWER(m.content) LIKE LOWER(CONCAT('%', :q, '%'))
            OR LOWER(m.sender.firstName) LIKE LOWER(CONCAT('%', :q, '%'))
            OR LOWER(COALESCE(m.sender.lastName, '')) LIKE LOWER(CONCAT('%', :q, '%'))
            OR LOWER(COALESCE(m.attachmentName, '')) LIKE LOWER(CONCAT('%', :q, '%'))
          )
        ORDER BY m.createdAt ASC
    """)
    List<ChatMessage> searchInChannel(
            @Param("channelId") UUID channelId,
            @Param("q") String query
    );
}
