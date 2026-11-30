package com.Santhosh1802.ProjectManagement.attachment.controller;

import com.Santhosh1802.ProjectManagement.attachment.dto.ProjectFileDtos.ProjectFileResponse;
import com.Santhosh1802.ProjectManagement.attachment.dto.ProjectFileDtos.ProjectStorageSummaryResponse;
import com.Santhosh1802.ProjectManagement.attachment.service.ProjectFileService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ProjectFileController {

    private final ProjectFileService projectFileService;

    public ProjectFileController(ProjectFileService projectFileService) {
        this.projectFileService = projectFileService;
    }

    @GetMapping("/projects/{projectId}/files")
    public ResponseEntity<ApiResponse<ProjectStorageSummaryResponse>> getProjectStorage(
            @PathVariable UUID projectId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project files retrieved successfully",
                projectFileService.getProjectStorage(projectId, authentication)
        ));
    }

    @PostMapping(value = "/projects/{projectId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<ProjectFileResponse>> uploadProjectFile(
            @PathVariable UUID projectId,
            @RequestParam("file") MultipartFile file,
            Authentication authentication
    ) {
        ProjectFileResponse uploaded = projectFileService.uploadProjectFile(projectId, file, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Project file uploaded successfully",
                uploaded
        ));
    }

    @GetMapping("/project-files/{fileId}/download")
    public ResponseEntity<Resource> downloadProjectFile(@PathVariable UUID fileId) {
        ProjectFileService.FileDownload download = projectFileService.loadFile(fileId);
        boolean isInlineImage = download.contentType() != null && download.contentType().startsWith("image/");
        String disposition = (isInlineImage ? "inline" : "attachment")
                + "; filename=\"" + download.fileName() + "\"";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        download.contentType() != null ? download.contentType() : "application/octet-stream"))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
                .body(download.resource());
    }

    @DeleteMapping("/project-files/{fileId}")
    public ResponseEntity<ApiResponse<Void>> deleteProjectFile(
            @PathVariable UUID fileId,
            Authentication authentication
    ) {
        projectFileService.deleteFile(fileId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Project file deleted successfully",
                null
        ));
    }
}
