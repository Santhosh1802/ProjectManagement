package com.Santhosh1802.ProjectManagement.savedview.controller;

import com.Santhosh1802.ProjectManagement.savedview.dto.CreateSavedViewRequest;
import com.Santhosh1802.ProjectManagement.savedview.dto.SavedViewResponse;
import com.Santhosh1802.ProjectManagement.savedview.dto.UpdateSavedViewRequest;
import com.Santhosh1802.ProjectManagement.savedview.entity.ViewTarget;
import com.Santhosh1802.ProjectManagement.savedview.service.SavedViewService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/saved-views")
@Validated
public class SavedViewController {

    private final SavedViewService savedViewService;

    @Autowired
    public SavedViewController(SavedViewService savedViewService) {
        this.savedViewService = savedViewService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SavedViewResponse>>> getSavedViews(
            @RequestParam(required = false) ViewTarget target,
            Authentication authentication
    ) {
        List<SavedViewResponse> views = savedViewService.getSavedViews(target, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Saved views retrieved",
                views
        ));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SavedViewResponse>> createSavedView(
            @Valid @RequestBody CreateSavedViewRequest request,
            Authentication authentication
    ) {
        SavedViewResponse created = savedViewService.createSavedView(request, authentication);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "Saved view created successfully",
                created
        ));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<SavedViewResponse>> updateSavedView(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateSavedViewRequest request,
            Authentication authentication
    ) {
        SavedViewResponse updated = savedViewService.updateSavedView(id, request, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Saved view updated successfully",
                updated
        ));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Boolean>> deleteSavedView(
            @PathVariable UUID id,
            Authentication authentication
    ) {
        savedViewService.deleteSavedView(id, authentication);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Saved view deleted successfully",
                true
        ));
    }
}
