package com.Santhosh1802.ProjectManagement.integrations.repository;

import com.Santhosh1802.ProjectManagement.integrations.entity.CalendarFeedToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface CalendarFeedTokenRepository extends JpaRepository<CalendarFeedToken, UUID> {
    Optional<CalendarFeedToken> findByUserId(UUID userId);
    Optional<CalendarFeedToken> findByFeedToken(String feedToken);
}
