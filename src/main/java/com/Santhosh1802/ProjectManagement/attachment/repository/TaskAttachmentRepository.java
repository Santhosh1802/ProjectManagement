package com.Santhosh1802.ProjectManagement.attachment.repository;

import com.Santhosh1802.ProjectManagement.attachment.entity.TaskAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TaskAttachmentRepository extends JpaRepository<TaskAttachment, UUID> {
    List<TaskAttachment> findByTaskIdOrderByCreatedAtDesc(UUID taskId);
}
