package com.Santhosh1802.ProjectManagement.savedview.service;

import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.savedview.dto.CreateSavedViewRequest;
import com.Santhosh1802.ProjectManagement.savedview.dto.SavedViewResponse;
import com.Santhosh1802.ProjectManagement.savedview.dto.UpdateSavedViewRequest;
import com.Santhosh1802.ProjectManagement.savedview.entity.SavedView;
import com.Santhosh1802.ProjectManagement.savedview.entity.ViewTarget;
import com.Santhosh1802.ProjectManagement.savedview.repository.SavedViewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SavedViewServiceTest {

    @Mock
    private SavedViewRepository savedViewRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private ProjectMemberRepository projectMemberRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private SavedViewService savedViewService;

    private User user;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        user = new User();
        user.setId(userId);
        user.setEmail("test@example.com");
        user.setFirstName("Alice");
        user.setLastName("Smith");

        lenient().when(authentication.getName()).thenReturn("test@example.com");
        lenient().when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));
    }

    @Test
    @DisplayName("Should create personal saved view successfully")
    void testCreatePersonalSavedView() {
        CreateSavedViewRequest request = CreateSavedViewRequest.builder()
                .name("High Priority Tasks")
                .viewTarget(ViewTarget.TASKS)
                .filtersJson("{\"priorities\":[\"HIGH\",\"URGENT\"]}")
                .sortBy("dueDate")
                .sortOrder("asc")
                .isDefault(true)
                .build();

        SavedView saved = SavedView.builder()
                .id(UUID.randomUUID())
                .name("High Priority Tasks")
                .viewTarget(ViewTarget.TASKS)
                .filtersJson(request.getFiltersJson())
                .sortBy("dueDate")
                .sortOrder("asc")
                .isDefault(true)
                .owner(user)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        when(savedViewRepository.save(any(SavedView.class))).thenReturn(saved);

        SavedViewResponse res = savedViewService.createSavedView(request, authentication);

        assertNotNull(res);
        assertEquals("High Priority Tasks", res.getName());
        assertTrue(res.isDefault());
        assertTrue(res.isOwnedByCurrentUser());
        verify(savedViewRepository).clearDefaultViewsForOwnerAndTarget(user, ViewTarget.TASKS);
        verify(savedViewRepository).save(any(SavedView.class));
    }

    @Test
    @DisplayName("Should reject shared view without project")
    void testCreateSharedViewWithoutProjectFails() {
        CreateSavedViewRequest request = CreateSavedViewRequest.builder()
                .name("Shared View")
                .viewTarget(ViewTarget.TASKS)
                .filtersJson("{}")
                .isShared(true)
                .projectId(null)
                .build();

        assertThrows(IllegalArgumentException.class, () ->
                savedViewService.createSavedView(request, authentication)
        );
    }

    @Test
    @DisplayName("Should prevent modifying another user's view")
    void testUpdateNonOwnedViewFails() {
        UUID viewId = UUID.randomUUID();
        User otherOwner = new User();
        otherOwner.setId(UUID.randomUUID());

        SavedView view = SavedView.builder()
                .id(viewId)
                .name("Other's View")
                .viewTarget(ViewTarget.TASKS)
                .filtersJson("{}")
                .owner(otherOwner)
                .build();

        when(savedViewRepository.findById(viewId)).thenReturn(Optional.of(view));

        UpdateSavedViewRequest req = UpdateSavedViewRequest.builder()
                .name("New Name")
                .build();

        assertThrows(AccessDeniedException.class, () ->
                savedViewService.updateSavedView(viewId, req, authentication)
        );
    }
}
