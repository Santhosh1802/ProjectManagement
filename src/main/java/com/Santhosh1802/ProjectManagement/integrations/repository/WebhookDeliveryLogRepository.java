package com.Santhosh1802.ProjectManagement.integrations.repository;

import com.Santhosh1802.ProjectManagement.integrations.entity.WebhookDeliveryLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface WebhookDeliveryLogRepository extends JpaRepository<WebhookDeliveryLog, UUID> {
    List<WebhookDeliveryLog> findByWebhookIdOrderByDeliveredAtDesc(UUID webhookId, Pageable pageable);
}
