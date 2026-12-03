package com.Santhosh1802.ProjectManagement.attachment.service;

import com.Santhosh1802.ProjectManagement.attachment.dto.CreateExternalLinkAttachmentRequest;
import com.Santhosh1802.ProjectManagement.attachment.dto.TaskAttachmentResponse;
import com.Santhosh1802.ProjectManagement.attachment.entity.TaskAttachment;
import com.Santhosh1802.ProjectManagement.attachment.event.TaskAttachmentAddedEvent;
import com.Santhosh1802.ProjectManagement.attachment.repository.TaskAttachmentRepository;
import com.Santhosh1802.ProjectManagement.attachment.storage.LocalDiskStorageProvider;
import com.Santhosh1802.ProjectManagement.attachment.storage.StorageProvider;
import com.Santhosh1802.ProjectManagement.tasks.entity.Task;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.tasks.exception.TaskNotFoundException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.tasks.repository.TaskRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
public class TaskAttachmentService {

    private static final long MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024; // 10 MB

    private final TaskAttachmentRepository attachmentRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final StorageProvider storageProvider;

    public TaskAttachmentService(
            TaskAttachmentRepository attachmentRepository,
            TaskRepository taskRepository,
            UserRepository userRepository,
            ApplicationEventPublisher eventPublisher,
            @Value("${app.storage.upload-dir:target/uploads}") String uploadDir
    ) {
        this(attachmentRepository, taskRepository, userRepository, eventPublisher, new LocalDiskStorageProvider(uploadDir));
    }

    @Autowired
    public TaskAttachmentService(
            TaskAttachmentRepository attachmentRepository,
            TaskRepository taskRepository,
            UserRepository userRepository,
            ApplicationEventPublisher eventPublisher,
            StorageProvider storageProvider
    ) {
        this.attachmentRepository = attachmentRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
        this.storageProvider = storageProvider;
    }

    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canViewTask(#taskId, authentication)")
    @Transactional(readOnly = true)
    public List<TaskAttachmentResponse> listAttachments(UUID taskId, Authentication authentication) {
        if (!taskRepository.existsById(taskId)) {
            throw new TaskNotFoundException("Task not found with id: " + taskId);
        }
        return attachmentRepository.findByTaskIdOrderByCreatedAtDesc(taskId).stream()
                .map(this::toResponse)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canViewTask(#taskId, authentication)")
    @Transactional
    public TaskAttachmentResponse uploadAttachment(UUID taskId, MultipartFile file, Authentication authentication) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file cannot be empty");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("File size exceeds maximum allowed limit of 10MB");
        }

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId));
        User uploader = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "attachment";
        String sanitizedFileName = Paths.get(originalName).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        String storageKey = taskId + "/" + UUID.randomUUID() + "_" + sanitizedFileName;
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        try {
            storageProvider.store(storageKey, file.getInputStream(), file.getSize(), contentType);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store uploaded file", e);
        }

        TaskAttachment attachment = TaskAttachment.builder()
                .task(task)
                .uploadedBy(uploader)
                .fileName(sanitizedFileName)
                .contentType(contentType)
                .fileSize(file.getSize())
                .storageKey(storageKey)
                .attachmentType("FILE")
                .storageProvider(storageProvider.providerId())
                .build();

        TaskAttachment saved = attachmentRepository.save(attachment);

        UUID projectId = task.getProject() != null ? task.getProject().getId() : null;
        eventPublisher.publishEvent(TaskAttachmentAddedEvent.of(
                saved.getId(),
                task.getId(),
                projectId,
                uploader.getId(),
                saved.getFileName()
        ));

        return toResponse(saved);
    }

    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canViewTask(#taskId, authentication)")
    @Transactional
    public TaskAttachmentResponse attachExternalLink(
            UUID taskId,
            CreateExternalLinkAttachmentRequest request,
            Authentication authentication
    ) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException("Task not found with id: " + taskId));
        User uploader = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        String provider = (request.getExternalProvider() != null && !request.getExternalProvider().isBlank())
                ? request.getExternalProvider().trim().toUpperCase()
                : "OTHER";

        TaskAttachment attachment = TaskAttachment.builder()
                .task(task)
                .uploadedBy(uploader)
                .fileName(request.getTitle().trim())
                .contentType("text/uri-list")
                .fileSize(0L)
                .storageKey("ext/" + taskId + "/" + UUID.randomUUID())
                .attachmentType("EXTERNAL_LINK")
                .storageProvider("EXTERNAL_LINK")
                .externalUrl(request.getExternalUrl().trim())
                .externalProvider(provider)
                .build();

        TaskAttachment saved = attachmentRepository.save(attachment);

        UUID projectId = task.getProject() != null ? task.getProject().getId() : null;
        eventPublisher.publishEvent(TaskAttachmentAddedEvent.of(
                saved.getId(),
                task.getId(),
                projectId,
                uploader.getId(),
                saved.getFileName()
        ));

        return toResponse(saved);
    }

    @PreAuthorize("hasRole('ADMIN') or @taskAuthorization.canViewTask(@taskAttachmentService.resolveTaskId(#attachmentId), authentication)")
    @Transactional(readOnly = true)
    public AttachmentDownload loadAttachment(UUID attachmentId, Authentication authentication) {
        TaskAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new IllegalArgumentException("Attachment not found with id: " + attachmentId));

        if ("EXTERNAL_LINK".equalsIgnoreCase(attachment.getAttachmentType())) {
            throw new IllegalArgumentException("External link attachments should be opened directly via their URL");
        }

        try {
            Resource resource = storageProvider.load(attachment.getStorageKey());
            return new AttachmentDownload(attachment.getFileName(), attachment.getContentType(), resource);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read attachment resource", e);
        }
    }

    @Transactional
    public void deleteAttachment(UUID attachmentId, Authentication authentication) {
        TaskAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new IllegalArgumentException("Attachment not found with id: " + attachmentId));

        boolean isAdmin = SecurityUtil.isAdmin(authentication);
        boolean isUploader = attachment.getUploadedBy() != null
                && attachment.getUploadedBy().getEmail().equalsIgnoreCase(authentication.getName());
        boolean isProjectOwner = attachment.getTask() != null
                && attachment.getTask().getProject() != null
                && attachment.getTask().getProject().getOwner() != null
                && attachment.getTask().getProject().getOwner().getEmail().equalsIgnoreCase(authentication.getName());

        if (!isAdmin && !isUploader && !isProjectOwner) {
            throw new AccessDeniedException("You are not authorized to delete this attachment");
        }

        if (!"EXTERNAL_LINK".equalsIgnoreCase(attachment.getAttachmentType())) {
            try {
                storageProvider.delete(attachment.getStorageKey());
            } catch (IOException ignored) {
            }
        }

        attachmentRepository.delete(attachment);
    }

    public UUID resolveTaskId(UUID attachmentId) {
        return attachmentRepository.findById(attachmentId)
                .map(a -> a.getTask().getId())
                .orElseThrow(() -> new IllegalArgumentException("Attachment not found with id: " + attachmentId));
    }

    private TaskAttachmentResponse toResponse(TaskAttachment a) {
        User u = a.getUploadedBy();
        String uploaderName = u != null
                ? (u.getFirstName() + (u.getLastName() != null ? " " + u.getLastName() : "")).trim()
                : "Unknown";
        return new TaskAttachmentResponse(
                a.getId(),
                a.getTask().getId(),
                u != null ? u.getId() : null,
                uploaderName,
                u != null ? u.getEmail() : "",
                a.getFileName(),
                a.getContentType(),
                a.getFileSize(),
                a.getCreatedAt(),
                a.getAttachmentType() != null ? a.getAttachmentType() : "FILE",
                a.getStorageProvider() != null ? a.getStorageProvider() : "LOCAL",
                a.getExternalUrl(),
                a.getExternalProvider()
        );
    }

    public record AttachmentDownload(String fileName, String contentType, Resource resource) {
    }
}
