package com.Santhosh1802.ProjectManagement.meetings.repository;

import com.Santhosh1802.ProjectManagement.meetings.entity.MeetingParticipant;
import com.Santhosh1802.ProjectManagement.meetings.entity.MeetingParticipantStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeetingParticipantRepository extends JpaRepository<MeetingParticipant, UUID> {

    List<MeetingParticipant> findByMeetingIdOrderByJoinedAtAsc(UUID meetingId);

    List<MeetingParticipant> findByMeetingIdAndStatusOrderByJoinedAtAsc(UUID meetingId, MeetingParticipantStatus status);

    Optional<MeetingParticipant> findByMeetingIdAndUserId(UUID meetingId, UUID userId);

    @Query("""
            SELECT p.meeting.id, COUNT(p.id)
            FROM MeetingParticipant p
            WHERE p.meeting.id IN :meetingIds AND p.status = :status
            GROUP BY p.meeting.id
            """)
    List<Object[]> countByMeetingIdsAndStatus(
            @Param("meetingIds") Collection<UUID> meetingIds,
            @Param("status") MeetingParticipantStatus status
    );
}
