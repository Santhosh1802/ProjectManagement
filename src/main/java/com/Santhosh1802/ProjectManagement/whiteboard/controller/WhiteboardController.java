package com.Santhosh1802.ProjectManagement.whiteboard.controller;

import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import com.Santhosh1802.ProjectManagement.whiteboard.dto.WhiteboardDtos.CreateWhiteboardRequest;
import com.Santhosh1802.ProjectManagement.whiteboard.dto.WhiteboardDtos.UpdateWhiteboardRequest;
import com.Santhosh1802.ProjectManagement.whiteboard.dto.WhiteboardDtos.WhiteboardResponse;
import com.Santhosh1802.ProjectManagement.whiteboard.service.WhiteboardService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/whiteboards")
public class WhiteboardController {

    private final WhiteboardService whiteboardService;

    public WhiteboardController(WhiteboardService whiteboardService) {
        this.whiteboardService = whiteboardService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<WhiteboardResponse>>> listWhiteboards(
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            @RequestParam(required = false) UUID projectId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Whiteboards retrieved successfully",
                whiteboardService.listWhiteboards(workspaceId, projectId, authentication)
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<WhiteboardResponse>> getWhiteboard(
            @PathVariable UUID id,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Whiteboard retrieved successfully",
                whiteboardService.getWhiteboard(id, workspaceId, authentication)
        ));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<WhiteboardResponse>> createWhiteboard(
            @Valid @RequestBody CreateWhiteboardRequest request,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        WhiteboardResponse created = whiteboardService.createWhiteboard(request, workspaceId, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Whiteboard created successfully",
                created
        ));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<WhiteboardResponse>> updateWhiteboard(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateWhiteboardRequest request,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Whiteboard saved successfully",
                whiteboardService.updateWhiteboard(id, request, workspaceId, authentication)
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteWhiteboard(
            @PathVariable UUID id,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        whiteboardService.deleteWhiteboard(id, workspaceId, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Whiteboard deleted successfully",
                null
        ));
    }
}
