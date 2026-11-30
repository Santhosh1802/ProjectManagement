package com.Santhosh1802.ProjectManagement.whiteboard.service;

import com.Santhosh1802.ProjectManagement.projects.authorization.ProjectMemberAuthorization;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.platform.realtime.service.RealtimePushService;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import com.Santhosh1802.ProjectManagement.whiteboard.dto.WhiteboardDtos.CreateWhiteboardRequest;
import com.Santhosh1802.ProjectManagement.whiteboard.dto.WhiteboardDtos.UpdateWhiteboardRequest;
import com.Santhosh1802.ProjectManagement.whiteboard.dto.WhiteboardDtos.WhiteboardResponse;
import com.Santhosh1802.ProjectManagement.whiteboard.entity.Whiteboard;
import com.Santhosh1802.ProjectManagement.whiteboard.event.WhiteboardUpdatedEvent;
import com.Santhosh1802.ProjectManagement.whiteboard.repository.WhiteboardRepository;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.service.WorkspaceService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class WhiteboardService {

    private final WhiteboardRepository whiteboardRepository;
    private final WorkspaceService workspaceService;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final RealtimePushService realtimePushService;
    private final ProjectMemberAuthorization projectMemberAuthorization;

    public WhiteboardService(
            WhiteboardRepository whiteboardRepository,
            WorkspaceService workspaceService,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            ApplicationEventPublisher eventPublisher,
            RealtimePushService realtimePushService,
            ProjectMemberAuthorization projectMemberAuthorization
    ) {
        this.whiteboardRepository = whiteboardRepository;
        this.workspaceService = workspaceService;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
        this.realtimePushService = realtimePushService;
        this.projectMemberAuthorization = projectMemberAuthorization;
    }

    @Transactional(readOnly = true)
    public List<WhiteboardResponse> listWhiteboards(UUID workspaceId, UUID projectId, Authentication authentication) {
        Workspace workspace = workspaceService.resolveActiveWorkspace(workspaceId, authentication);
        List<Whiteboard> boards = projectId != null
                ? whiteboardRepository.findByWorkspaceIdAndProjectIdOrderByUpdatedAtDesc(workspace.getId(), projectId)
                : whiteboardRepository.findByWorkspaceIdOrderByUpdatedAtDesc(workspace.getId());
        return boards.stream()
                .filter(board -> canViewProjectScope(board, authentication))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public WhiteboardResponse getWhiteboard(UUID id, UUID workspaceId, Authentication authentication) {
        Whiteboard board = whiteboardRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Whiteboard not found with id: " + id));
        validateAccess(board, workspaceId, authentication);
        return toResponse(board);
    }

    @Transactional
    public WhiteboardResponse createWhiteboard(CreateWhiteboardRequest request, UUID workspaceId, Authentication authentication) {
        Workspace workspace = workspaceService.resolveActiveWorkspace(workspaceId, authentication);
        User creator = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        Project project = null;
        if (request.projectId() != null) {
            project = projectRepository.findById(request.projectId())
                    .orElseThrow(() -> new ProjectNotFoundException("Project not found: " + request.projectId()));
            if (!SecurityUtil.isAdmin(authentication)
                    && !projectMemberAuthorization.canViewProject(project.getId(), authentication)) {
                throw new AccessDeniedException("You must be a member of the selected project to create a project-only whiteboard");
            }
        }

        Whiteboard board = Whiteboard.builder()
                .title(request.title().trim())
                .workspace(workspace)
                .project(project)
                .createdBy(creator)
                .updatedBy(creator)
                .canvasJson(request.canvasJson() != null && !request.canvasJson().isBlank() ? request.canvasJson() : "[]")
                .meetingNotes(request.meetingNotes() != null ? request.meetingNotes() : "")
                .version(1L)
                .build();

        Whiteboard saved = whiteboardRepository.save(board);
        return toResponse(saved);
    }

    @Transactional
    public WhiteboardResponse updateWhiteboard(UUID id, UpdateWhiteboardRequest request, UUID workspaceId, Authentication authentication) {
        Whiteboard board = whiteboardRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Whiteboard not found with id: " + id));
        validateAccess(board, workspaceId, authentication);

        User actor = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new UserNotFoundException("Authenticated user not found"));

        board.setTitle(request.title().trim());
        if (request.canvasJson() != null) {
            board.setCanvasJson(request.canvasJson());
        }
        if (request.meetingNotes() != null) {
            board.setMeetingNotes(request.meetingNotes());
        }
        if (Boolean.TRUE.equals(request.workspaceWide())) {
            board.setProject(null);
        } else if (request.projectId() != null) {
            Project targetProject = projectRepository.findById(request.projectId())
                    .orElseThrow(() -> new ProjectNotFoundException("Project not found: " + request.projectId()));
            if (!SecurityUtil.isAdmin(authentication)
                    && !projectMemberAuthorization.canViewProject(targetProject.getId(), authentication)) {
                throw new AccessDeniedException("You must be a member of the selected project to assign this whiteboard");
            }
            board.setProject(targetProject);
        }
        board.setUpdatedBy(actor);
        board.setVersion(board.getVersion() + 1);

        Whiteboard saved = whiteboardRepository.save(board);
        WhiteboardResponse response = toResponse(saved);

        eventPublisher.publishEvent(WhiteboardUpdatedEvent.of(
                saved.getId(),
                saved.getWorkspace().getId(),
                actor.getId(),
                saved.getVersion()
        ));
        realtimePushService.broadcastWhiteboardUpdate(saved.getId(), response);

        return response;
    }

    @Transactional
    public void deleteWhiteboard(UUID id, UUID workspaceId, Authentication authentication) {
        Whiteboard board = whiteboardRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Whiteboard not found with id: " + id));
        validateAccess(board, workspaceId, authentication);

        boolean isAdmin = SecurityUtil.isAdmin(authentication);
        boolean isCreator = board.getCreatedBy() != null
                && board.getCreatedBy().getEmail().equalsIgnoreCase(authentication.getName());
        boolean isWorkspaceOwner = board.getWorkspace() != null
                && board.getWorkspace().getOwner() != null
                && board.getWorkspace().getOwner().getEmail().equalsIgnoreCase(authentication.getName());

        if (!isAdmin && !isCreator && !isWorkspaceOwner) {
            throw new AccessDeniedException("Only the board creator, workspace owner, or admin can delete this whiteboard");
        }

        whiteboardRepository.delete(board);
    }

    private void validateAccess(Whiteboard board, UUID workspaceId, Authentication authentication) {
        if (SecurityUtil.isAdmin(authentication)) {
            return;
        }
        UUID effectiveWorkspaceId = workspaceId != null ? workspaceId : board.getWorkspace().getId();
        Workspace resolved = workspaceService.resolveActiveWorkspace(effectiveWorkspaceId, authentication);
        if (!board.getWorkspace().getId().equals(resolved.getId())) {
            throw new AccessDeniedException("You do not have access to this whiteboard");
        }
        if (!canViewProjectScope(board, authentication)) {
            throw new AccessDeniedException("This whiteboard is shared only with project members");
        }
    }

    private boolean canViewProjectScope(Whiteboard board, Authentication authentication) {
        if (board.getProject() == null || SecurityUtil.isAdmin(authentication)) {
            return true;
        }
        if (board.getCreatedBy() != null
                && board.getCreatedBy().getEmail().equalsIgnoreCase(authentication.getName())) {
            return true;
        }
        return projectMemberAuthorization.canViewProject(board.getProject().getId(), authentication);
    }

    private WhiteboardResponse toResponse(Whiteboard b) {
        return new WhiteboardResponse(
                b.getId(),
                b.getTitle(),
                b.getWorkspace() != null ? b.getWorkspace().getId() : null,
                b.getProject() != null ? b.getProject().getId() : null,
                b.getProject() != null ? b.getProject().getName() : null,
                b.getCreatedBy() != null ? b.getCreatedBy().getId() : null,
                formatName(b.getCreatedBy()),
                formatName(b.getUpdatedBy()),
                b.getCanvasJson(),
                b.getMeetingNotes(),
                b.getVersion(),
                b.getCreatedAt(),
                b.getUpdatedAt()
        );
    }

    private String formatName(User u) {
        if (u == null) return "Unknown";
        String full = (u.getFirstName() + (u.getLastName() != null ? " " + u.getLastName() : "")).trim();
        return full.isEmpty() ? u.getEmail() : full;
    }
}
