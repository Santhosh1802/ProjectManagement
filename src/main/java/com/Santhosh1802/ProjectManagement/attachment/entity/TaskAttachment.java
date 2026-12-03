package com.Santhosh1802.ProjectManagement.attachment.entity;

import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "task_attachments", indexes = {
        @Index(name = "idx_task_attachments_task_id", columnList = "task_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaskAttachment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by_id", nullable = false)
    private User uploadedBy;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "content_type", nullable = false, length = 150)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(name = "storage_key", nullable = false, unique = true, length = 500)
    private String storageKey;

    @Builder.Default
    @Column(name = "attachment_type", nullable = false, length = 20, columnDefinition = "varchar(20) default 'FILE'")
    private String attachmentType = "FILE";

    @Builder.Default
    @Column(name = "storage_provider", nullable = false, length = 32, columnDefinition = "varchar(32) default 'LOCAL'")
    private String storageProvider = "LOCAL";

    @Column(name = "external_url", length = 1000)
    private String externalUrl;

    @Column(name = "external_provider", length = 40)
    private String externalProvider;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
