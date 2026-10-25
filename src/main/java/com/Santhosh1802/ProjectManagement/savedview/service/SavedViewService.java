package com.Santhosh1802.ProjectManagement.savedview.service;

import com.Santhosh1802.ProjectManagement.entity.Project;
import com.Santhosh1802.ProjectManagement.entity.ProjectMember;
import com.Santhosh1802.ProjectManagement.entity.User;
import com.Santhosh1802.ProjectManagement.exception.project.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.exception.user.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.savedview.dto.CreateSavedViewRequest;
import com.Santhosh1802.ProjectManagement.savedview.dto.SavedViewResponse;
import com.Santhosh1802.ProjectManagement.savedview.dto.UpdateSavedViewRequest;
import com.Santhosh1802.ProjectManagement.savedview.entity.SavedView;
import com.Santhosh1802.ProjectManagement.savedview.entity.ViewTarget;
import com.Santhosh1802.ProjectManagement.savedview.repository.SavedViewRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class SavedViewService {

    private final SavedViewRepository savedViewRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserRepository userRepository;

    @Autowired
    public SavedViewService(
            SavedViewRepository savedViewRepository,
            ProjectRepository projectRepository,
            ProjectMemberRepository projectMemberRepository,
            UserRepository userRepository
    ) {
        this.savedViewRepository = savedViewRepository;
        this.projectRepository = projectRepository;
        this.projectMemberRepository = projectMemberRepository;
        this.userRepository = userRepository;
    }

    private User getAuthenticatedUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));
    }

    private Set<UUID> getAccessibleProjectIds(User user, boolean isAdmin) {
        if (isAdmin) {
            return Collections.emptySet();
        }
        Set<UUID> projectIds = new HashSet<>();
        List<Project> owned = projectRepository.findProjectsByOwner(user);
        for (Project p : owned) {
            projectIds.add(p.getId());
        }
        List<ProjectMember> memberships = projectMemberRepository.findByUserId(
                user.getId(), org.springframework.data.domain.Pageable.unpaged()
        ).getContent();
        for (ProjectMember m : memberships) {
            if (m.getProject() != null) {
                projectIds.add(m.getProject().getId());
            }
        }
        return projectIds;
    }

    @Transactional(readOnly = true)
    public List<SavedViewResponse> getSavedViews(ViewTarget target, Authentication authentication) {
        User user = getAuthenticatedUser(authentication);
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        Set<UUID> accessibleProjects = getAccessibleProjectIds(user, isAdmin);
        Collection<UUID> queryProjects = accessibleProjects.isEmpty() ? List.of(UUID.randomUUID()) : accessibleProjects;

        List<SavedView> views;
        if (target != null) {
            views = savedViewRepository.findAccessibleViewsByTarget(target, user.getId(), queryProjects);
        } else {
            views = savedViewRepository.findAccessibleViews(user.getId(), queryProjects);
        }

        return views.stream()
                .map(v -> SavedViewResponse.fromEntity(v, user.getId()))
                .toList();
    }

    @Transactional
    public SavedViewResponse createSavedView(CreateSavedViewRequest request, Authentication authentication) {
        User user = getAuthenticatedUser(authentication);

        Project project = null;
        if (request.getProjectId() != null) {
            project = projectRepository.findById(request.getProjectId())
                    .orElseThrow(() -> new ProjectNotFoundException("Project not found: " + request.getProjectId()));
            
            boolean isAdmin = authentication.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
            boolean isOwner = project.getOwner() != null && project.getOwner().getId().equals(user.getId());
            boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), user.getId());

            if (!isAdmin && !isOwner && !isMember) {
                throw new AccessDeniedException("You do not have access to this project");
            }
        }

        boolean isShared = Boolean.TRUE.equals(request.getIsShared());
        if (isShared && project == null) {
            throw new IllegalArgumentException("Shared views must be attached to a specific project");
        }

        boolean isDefault = Boolean.TRUE.equals(request.getIsDefault());
        if (isDefault) {
            savedViewRepository.clearDefaultViewsForOwnerAndTarget(user, request.getViewTarget());
        }

        SavedView savedView = SavedView.builder()
                .name(request.getName().trim())
                .viewTarget(request.getViewTarget())
                .filtersJson(request.getFiltersJson())
                .sortBy(request.getSortBy())
                .sortOrder(request.getSortOrder() != null ? request.getSortOrder() : "desc")
                .isDefault(isDefault)
                .isShared(isShared)
                .project(project)
                .owner(user)
                .build();

        SavedView saved = savedViewRepository.save(savedView);
        return SavedViewResponse.fromEntity(saved, user.getId());
    }

    @Transactional
    public SavedViewResponse updateSavedView(UUID viewId, UpdateSavedViewRequest request, Authentication authentication) {
        User user = getAuthenticatedUser(authentication);
        SavedView view = savedViewRepository.findById(viewId)
                .orElseThrow(() -> new IllegalArgumentException("Saved view not found: " + viewId));

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin && !view.getOwner().getId().equals(user.getId())) {
            throw new AccessDeniedException("You can only modify your own saved views");
        }

        if (request.getName() != null && !request.getName().isBlank()) {
            view.setName(request.getName().trim());
        }
        if (request.getFiltersJson() != null) {
            view.setFiltersJson(request.getFiltersJson());
        }
        if (request.getSortBy() != null) {
            view.setSortBy(request.getSortBy());
        }
        if (request.getSortOrder() != null) {
            view.setSortOrder(request.getSortOrder());
        }
        if (request.getProjectId() != null) {
            Project project = projectRepository.findById(request.getProjectId())
                    .orElseThrow(() -> new ProjectNotFoundException("Project not found: " + request.getProjectId()));
            view.setProject(project);
        }
        if (request.getIsShared() != null) {
            if (request.getIsShared() && view.getProject() == null) {
                throw new IllegalArgumentException("Shared views must be attached to a specific project");
            }
            view.setShared(request.getIsShared());
        }
        if (request.getIsDefault() != null) {
            if (request.getIsDefault()) {
                savedViewRepository.clearDefaultViewsForOwnerAndTarget(user, view.getViewTarget());
            }
            view.setDefault(request.getIsDefault());
        }

        SavedView updated = savedViewRepository.save(view);
        return SavedViewResponse.fromEntity(updated, user.getId());
    }

    @Transactional
    public void deleteSavedView(UUID viewId, Authentication authentication) {
        User user = getAuthenticatedUser(authentication);
        SavedView view = savedViewRepository.findById(viewId)
                .orElseThrow(() -> new IllegalArgumentException("Saved view not found: " + viewId));

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isAdmin && !view.getOwner().getId().equals(user.getId())) {
            throw new AccessDeniedException("You can only delete your own saved views");
        }

        savedViewRepository.delete(view);
    }
}
