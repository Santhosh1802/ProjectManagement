package com.Santhosh1802.ProjectManagement.timetracking.repository;

import com.Santhosh1802.ProjectManagement.timetracking.entity.TimeEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TimeEntryRepository extends JpaRepository<TimeEntry, UUID> {

    @Query("""
            SELECT te FROM TimeEntry te
            JOIN FETCH te.task t
            JOIN FETCH te.project p
            JOIN FETCH te.user u
            WHERE te.user.id = :userId AND te.running = true
            """)
    Optional<TimeEntry> findRunningByUserId(@Param("userId") UUID userId);

    @Query("""
            SELECT te FROM TimeEntry te
            JOIN FETCH te.task t
            JOIN FETCH te.project p
            JOIN FETCH te.user u
            WHERE te.task.id = :taskId
            ORDER BY te.running DESC, te.startedAt DESC
            """)
    List<TimeEntry> findAllByTaskIdWithDetails(@Param("taskId") UUID taskId);

    @Query("""
            SELECT COALESCE(SUM(te.durationMinutes), 0)
            FROM TimeEntry te
            WHERE te.task.id = :taskId
              AND te.running = false
              AND te.durationMinutes IS NOT NULL
            """)
    long sumLoggedMinutesByTaskId(@Param("taskId") UUID taskId);

    @Query("""
            SELECT te.task.id,
                   COALESCE(SUM(te.durationMinutes), 0),
                   COALESCE(SUM(CASE WHEN te.billable = true THEN te.durationMinutes ELSE 0 END), 0)
            FROM TimeEntry te
            WHERE te.task.id IN :taskIds
              AND te.running = false
              AND te.durationMinutes IS NOT NULL
            GROUP BY te.task.id
            """)
    List<Object[]> summarizeByTaskIds(@Param("taskIds") Collection<UUID> taskIds);

    @Query("""
            SELECT te FROM TimeEntry te
            JOIN FETCH te.task t
            JOIN FETCH te.project p
            JOIN FETCH te.user u
            WHERE te.user.id = :userId
              AND te.running = false
              AND te.startedAt >= :rangeStart
              AND te.startedAt < :rangeEnd
            ORDER BY te.startedAt DESC
            """)
    List<TimeEntry> findCompletedByUserInRange(
            @Param("userId") UUID userId,
            @Param("rangeStart") Instant rangeStart,
            @Param("rangeEnd") Instant rangeEnd
    );

    @Query("""
            SELECT te FROM TimeEntry te
            JOIN FETCH te.task t
            JOIN FETCH te.project p
            JOIN FETCH te.user u
            WHERE te.user.id = :userId
              AND te.project.id = :projectId
              AND te.running = false
              AND te.startedAt >= :rangeStart
              AND te.startedAt < :rangeEnd
            ORDER BY te.startedAt DESC
            """)
    List<TimeEntry> findCompletedByUserAndProjectInRange(
            @Param("userId") UUID userId,
            @Param("projectId") UUID projectId,
            @Param("rangeStart") Instant rangeStart,
            @Param("rangeEnd") Instant rangeEnd
    );

    @Query("""
            SELECT te.user.id,
                   te.billable,
                   te.hourlyRateSnapshot,
                   COALESCE(SUM(te.durationMinutes), 0)
            FROM TimeEntry te
            WHERE te.project.id = :projectId
              AND te.running = false
              AND te.durationMinutes IS NOT NULL
            GROUP BY te.user.id, te.billable, te.hourlyRateSnapshot
            """)
    List<Object[]> summarizeProjectLaborBuckets(@Param("projectId") UUID projectId);

    @Query("""
            SELECT te.user.id,
                   COALESCE(SUM(te.durationMinutes), 0)
            FROM TimeEntry te
            WHERE te.project.id = :projectId
              AND te.running = false
              AND te.durationMinutes IS NOT NULL
              AND te.startedAt >= :rangeStart
              AND te.startedAt < :rangeEnd
            GROUP BY te.user.id
            """)
    List<Object[]> sumProjectMinutesByUserInRange(
            @Param("projectId") UUID projectId,
            @Param("rangeStart") Instant rangeStart,
            @Param("rangeEnd") Instant rangeEnd
    );

    @Query("""
            SELECT te.project.id,
                   te.billable,
                   te.hourlyRateSnapshot,
                   COALESCE(SUM(te.durationMinutes), 0)
            FROM TimeEntry te
            WHERE te.project.id IN :projectIds
              AND te.running = false
              AND te.durationMinutes IS NOT NULL
            GROUP BY te.project.id, te.billable, te.hourlyRateSnapshot
            """)
    List<Object[]> summarizeByProjectIds(@Param("projectIds") Collection<UUID> projectIds);

    @Query("""
            SELECT te.startedAt, te.durationMinutes
            FROM TimeEntry te
            WHERE te.project.id IN :projectIds
              AND te.running = false
              AND te.durationMinutes IS NOT NULL
              AND te.startedAt >= :rangeStart
              AND te.startedAt < :rangeEnd
            """)
    List<Object[]> findCompletedStartAndMinutesByProjectIdsInRange(
            @Param("projectIds") Collection<UUID> projectIds,
            @Param("rangeStart") Instant rangeStart,
            @Param("rangeEnd") Instant rangeEnd
    );
}
