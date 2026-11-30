package com.Santhosh1802.ProjectManagement.search.controller;

import com.Santhosh1802.ProjectManagement.search.dto.GlobalSearchResponse;
import com.Santhosh1802.ProjectManagement.search.service.GlobalSearchService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/search")
public class GlobalSearchController {

    private final GlobalSearchService globalSearchService;

    @Autowired
    public GlobalSearchController(GlobalSearchService globalSearchService) {
        this.globalSearchService = globalSearchService;
    }

    @GetMapping("/global")
    public ResponseEntity<ApiResponse<GlobalSearchResponse>> globalSearch(
            @RequestParam(required = false, defaultValue = "") String keyword,
            @RequestParam(required = false, defaultValue = "5") int limit,
            @RequestHeader(value = "X-Workspace-Id", required = false) UUID workspaceId,
            Authentication authentication
    ) {
        GlobalSearchResponse response = globalSearchService.globalSearch(keyword, limit, authentication, workspaceId);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Search results retrieved",
                response
        ));
    }
}
