package com.Santhosh1802.ProjectManagement.attachment.service;

import com.Santhosh1802.ProjectManagement.attachment.dto.ProjectFileDtos.ProjectFileResponse;
import com.Santhosh1802.ProjectManagement.attachment.dto.ProjectFileDtos.ProjectStorageSummaryResponse;
import com.Santhosh1802.ProjectManagement.attachment.entity.ProjectFile;
import com.Santhosh1802.ProjectManagement.attachment.repository.ProjectFileRepository;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.superadmin.service.AccessPolicyService;
import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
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
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ProjectFileService {

    private static final long MAX_SINGLE_FILE_BYTES = 10 * 1024 * 1024L; // 10 MB per file

    private final ProjectFileRepository projectFileRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final AccessPolicyService accessPolicyService;
    private final Path uploadRoot;

    public ProjectFileService(
            ProjectFileRepository projectFileRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            @Autowired(required = false) AccessPolicyService accessPolicyService,
            @Value("${app.storage.upload-dir:target/uploads}") String uploadDir
    ) {
        this.projectFileRepository = projectFileRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.accessPolicyService = accessPolicyService;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.canView(#projectId, authentication)")
    @Transactional(readOnly = true)
    public ProjectStorageSummaryResponse getProjectStorage(UUID projectId, Authentication authentication) {
        if (!projectRepository.existsById(projectId)) {
            throw new ProjectNotFoundException("Project not found: " + projectId);
        }
        long usedBytes = projectFileRepository.sumFileSizeByProjectId(projectId);
        long maxBytes = getMaxProjectStorageBytes();
        int maxMb = (int) (maxBytes / (1024L * 1024L));
        List<ProjectFileResponse> files = projectFileRepository.findByProjectIdOrderByCreatedAtDesc(projectId)
                .stream()
                .map(this::toResponse)
                .toList();

        return new ProjectStorageSummaryResponse(projectId, usedBytes, maxBytes, maxMb, files);
    }

    @PreAuthorize("hasRole('ADMIN') or @projectAuthorization.canView(#projectId, authentication)")
    @Transactional
    public ProjectFileResponse uploadProjectFile(
            UUID projectId,
            MultipartFile file,
            Authentication authentication
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ProjectNotFoundException("Project not found: " + projectId));
        User uploader = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        return storeFileInternal(project, null, file, uploader, "PROJECT");
    }

    @Transactional
    public ProjectFileResponse storeChatAttachment(
            Project project,
            UUID channelId,
            MultipartFile file,
            User uploader
    ) {
        return storeFileInternal(project, channelId, file, uploader, "CHAT");
    }

    private ProjectFileResponse storeFileInternal(
            Project project,
            UUID channelId,
            MultipartFile file,
            User uploader,
            String sourceType
    ) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file cannot be empty");
        }
        if (file.getSize() > MAX_SINGLE_FILE_BYTES) {
            throw new IllegalArgumentException("File size exceeds maximum single-file limit of 10 MB");
        }

        if (project != null) {
            long usedBytes = projectFileRepository.sumFileSizeByProjectId(project.getId());
            long maxBytes = getMaxProjectStorageBytes();
            if (usedBytes + file.getSize() > maxBytes) {
                long maxMb = maxBytes / (1024L * 1024L);
                throw new IllegalArgumentException(
                        "Project storage limit (" + maxMb + " MB) exceeded. Delete unused files or ask a Super Admin to increase the project storage limit."
                );
            }
        }

        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
        String sanitizedFileName = Paths.get(originalName).getFileName().toString().replaceAll("[^a-zA-Z0-9._-]", "_");
        String folder = project != null
                ? "projects/" + project.getId()
                : "chat/" + (channelId != null ? channelId : "general");
        String storageKey = folder + "/" + UUID.randomUUID() + "_" + sanitizedFileName;

        Path targetPath = uploadRoot.resolve(storageKey).normalize();
        if (!targetPath.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Invalid file path");
        }

        try {
            Files.createDirectories(targetPath.getParent());
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Failed to store uploaded file", e);
        }

        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        ProjectFile entity = ProjectFile.builder()
                .project(project)
                .channelId(channelId)
                .uploadedBy(uploader)
                .fileName(sanitizedFileName)
                .contentType(contentType)
                .fileSize(file.getSize())
                .storageKey(storageKey)
                .sourceType(sourceType)
                .createdAt(Instant.now())
                .build();

        return toResponse(projectFileRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public FileDownload loadFile(UUID fileId) {
        ProjectFile file = projectFileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("File not found: " + fileId));

        Path filePath = uploadRoot.resolve(file.getStorageKey()).normalize();
        if (!filePath.startsWith(uploadRoot) || !Files.exists(filePath)) {
            throw new IllegalArgumentException("File not found on storage");
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            return new FileDownload(file.getFileName(), file.getContentType(), resource);
        } catch (MalformedURLException e) {
            throw new RuntimeException("Failed to read file resource", e);
        }
    }

    @Transactional
    public void deleteFile(UUID fileId, Authentication authentication) {
        ProjectFile file = projectFileRepository.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("File not found: " + fileId));

        boolean isAdmin = SecurityUtil.isAdmin(authentication);
        boolean isUploader = file.getUploadedBy() != null
                && file.getUploadedBy().getEmail().equalsIgnoreCase(authentication.getName());
        boolean isProjectOwner = file.getProject() != null
                && file.getProject().getOwner() != null
                && file.getProject().getOwner().getEmail().equalsIgnoreCase(authentication.getName());

        if (!isAdmin && !isUploader && !isProjectOwner) {
            throw new AccessDeniedException("Only the uploader, project owner, or admin can delete this file");
        }

        Path filePath = uploadRoot.resolve(file.getStorageKey()).normalize();
        try {
            if (filePath.startsWith(uploadRoot)) {
                Files.deleteIfExists(filePath);
            }
        } catch (IOException ignored) {
        }

        projectFileRepository.delete(file);
    }

    private long getMaxProjectStorageBytes() {
        if (accessPolicyService != null) {
            return accessPolicyService.getMaxProjectStorageBytes();
        }
        return 50L * 1024L * 1024L;
    }

    private ProjectFileResponse toResponse(ProjectFile f) {
        User u = f.getUploadedBy();
        String uploaderName = u != null
                ? (u.getFirstName() + (u.getLastName() != null ? " " + u.getLastName() : "")).trim()
                : "Unknown";
        return new ProjectFileResponse(
                f.getId(),
                f.getProject() != null ? f.getProject().getId() : null,
                f.getChannelId(),
                u != null ? u.getId() : null,
                uploaderName,
                u != null ? u.getEmail() : "",
                f.getFileName(),
                f.getContentType(),
                f.getFileSize(),
                f.getSourceType() != null ? f.getSourceType() : "PROJECT",
                "/api/project-files/" + f.getId() + "/download",
                f.getCreatedAt() != null ? f.getCreatedAt() : Instant.now()
        );
    }

    public record FileDownload(String fileName, String contentType, Resource resource) {
    }
}
