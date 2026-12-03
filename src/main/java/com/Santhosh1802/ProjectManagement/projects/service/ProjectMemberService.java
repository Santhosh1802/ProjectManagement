package com.Santhosh1802.ProjectManagement.projects.service;

import com.Santhosh1802.ProjectManagement.projects.dto.request.member.CreateProjectMemberRequest;
import com.Santhosh1802.ProjectManagement.projects.dto.request.member.DeleteProjectMemberRequest;
import com.Santhosh1802.ProjectManagement.projects.dto.request.member.GetByIdRequest;
import com.Santhosh1802.ProjectManagement.projects.dto.request.member.UpdateProjectMemberRoleRequest;
import com.Santhosh1802.ProjectManagement.projects.dto.response.GetProjectResponse;
import com.Santhosh1802.ProjectManagement.projects.dto.response.ProjectOwnerResponse;
import com.Santhosh1802.ProjectManagement.projects.dto.response.GetProjectMemberResponse;
import com.Santhosh1802.ProjectManagement.users.dto.response.GetUserResponse;
import com.Santhosh1802.ProjectManagement.projects.entity.Project;
import com.Santhosh1802.ProjectManagement.projects.entity.ProjectMember;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectMemberAlreadyExistException;
import com.Santhosh1802.ProjectManagement.projects.exception.ProjectMemberNotFoundException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectMemberRepository;
import com.Santhosh1802.ProjectManagement.projects.repository.ProjectRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.platform.dto.PageResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import org.springframework.context.ApplicationEventPublisher;
import com.Santhosh1802.ProjectManagement.projects.event.ProjectMemberAddedEvent;

@Service
public class ProjectMemberService {

    private final ProjectMemberRepository projectMemberRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceMemberRepository workspaceMemberRepository;
    private final com.Santhosh1802.ProjectManagement.superadmin.service.AccessPolicyService accessPolicyService;
    private final com.Santhosh1802.ProjectManagement.chat.service.ChatService chatService;

    public ProjectMemberService(
            ProjectMemberRepository projectMemberRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher,
            @Autowired(required = false) com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceMemberRepository workspaceMemberRepository
    ) {
        this(projectMemberRepository, projectRepository, userRepository, eventPublisher, workspaceMemberRepository, null, null);
    }

    public ProjectMemberService(
            ProjectMemberRepository projectMemberRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher,
            @Autowired(required = false) com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceMemberRepository workspaceMemberRepository,
            @Autowired(required = false) com.Santhosh1802.ProjectManagement.superadmin.service.AccessPolicyService accessPolicyService
    ) {
        this(projectMemberRepository, projectRepository, userRepository, eventPublisher, workspaceMemberRepository, accessPolicyService, null);
    }

    @Autowired
    public ProjectMemberService(
            ProjectMemberRepository projectMemberRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            @Autowired(required = false) ApplicationEventPublisher eventPublisher,
            @Autowired(required = false) com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceMemberRepository workspaceMemberRepository,
            @Autowired(required = false) com.Santhosh1802.ProjectManagement.superadmin.service.AccessPolicyService accessPolicyService,
            @Autowired(required = false) com.Santhosh1802.ProjectManagement.chat.service.ChatService chatService
    ) {
        this.projectMemberRepository = projectMemberRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.accessPolicyService = accessPolicyService;
        this.chatService = chatService;
    }

    /**
     * Converts a {@link Page} of {@link ProjectMember} entities into a
     * {@link PageResponse} containing {@link GetProjectMemberResponse} objects.
     *
     * <p>
     * Each {@link ProjectMember} entity is mapped to its corresponding response
     * DTO using {@link #returnGetProjectMemberResponse(ProjectMember)}.
     * Pagination metadata such as the current page, page size, total pages,
     * total elements, first-page status, and last-page status is also included.
     * </p>
     *
     * @param page the paginated project member entities to convert
     * @return a {@link PageResponse} containing project member response DTOs
     */
    private PageResponse<GetProjectMemberResponse> createPageResponse(
            Page<ProjectMember> page
    ) {
        return new PageResponse<>(
                page.getContent()
                        .stream()
                        .map(this::returnGetProjectMemberResponse)
                        .toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

    /**
     * Converts a {@link ProjectMember} entity into a
     * {@link GetProjectMemberResponse} DTO.
     *
     * <p>
     * The response contains the project member ID, complete user information,
     * project information including the project owner, the member's project role,
     * and the date on which the member joined the project.
     * </p>
     *
     * @param projectMember the project member entity to convert
     * @return the corresponding {@link GetProjectMemberResponse} DTO
     */
    private GetProjectMemberResponse returnGetProjectMemberResponse(ProjectMember projectMember) {
        return new GetProjectMemberResponse(
                projectMember.getId(),
                new GetUserResponse(
                        projectMember.getUser().getId(),
                        projectMember.getUser().getFirstName(),
                        projectMember.getUser().getLastName(),
                        projectMember.getUser().getEmail(),
                        projectMember.getUser().getUserRole(),
                        projectMember.getUser().getIsActive(),
                        projectMember.getUser().getEmailVerified(),
                        projectMember.getUser().getCreatedAt(),
                        projectMember.getUser().getUpdatedAt(),
                        projectMember.getUser().getLastLoginAt()
                ),
                new GetProjectResponse(
                        projectMember.getProject().getId(),
                        projectMember.getProject().getName(),
                        projectMember.getProject().getDescription(),
                        projectMember.getProject().getProjectStatus(),
                        projectMember.getProject().getStartDate(),
                        projectMember.getProject().getDueDate(),
                        new ProjectOwnerResponse(projectMember.getProject().getOwner().getId(),
                                projectMember.getProject().getOwner().getFirstName(),
                                projectMember.getProject().getOwner().getLastName(),
                                projectMember.getProject().getOwner().getEmail()),
                        projectMember.getProject().getCreatedAt(),
                        projectMember.getProject().getUpdatedAt()
                ),
                projectMember.getProjectRole(),
                projectMember.getJoinedAt(),
                projectMember.getWeeklyCapacityHours() != null ? projectMember.getWeeklyCapacityHours() : new java.math.BigDecimal("40.00"),
                projectMember.getHourlyRate()
        );
    }

    /**
     * Adds a user as a member of a project.
     *
     * <p>
     * The method verifies that the requested user and project exist before
     * creating the project membership. It also prevents the same user from
     * being added to the same project more than once.
     * </p>
     *
     * <p>
     * Access is restricted to administrators, project owners, and project
     * managers through method-level authorization.
     * </p>
     *
     * @param createProjectMemberRequest request containing the user ID,
     *                                   project ID, and project role
     * @return the newly created project member details
     * @throws UserNotFoundException              if the requested user does not exist
     * @throws ProjectNotFoundException           if the requested project does not exist
     * @throws ProjectMemberAlreadyExistException if the user is already a
     *                                            member of the project
     * @apiNote This method is used by the project member creation endpoint:
     * {@code POST /api/project-member/create}
     */
    @PreAuthorize(
            "hasRole('ADMIN') or " +
                    "@projectMemberAuthorization.canManageProject(" +
                    "#createProjectMemberRequest.projectId, authentication)"
    )
    @Transactional
    public GetProjectMemberResponse addMember(@P("createProjectMemberRequest") CreateProjectMemberRequest createProjectMemberRequest) {
        ProjectMember projectMember = new ProjectMember();
        User user = userRepository.findById(createProjectMemberRequest.getProjectMemberId()).orElseThrow(() ->
                new UserNotFoundException("User of id: " + createProjectMemberRequest.getProjectMemberId() + " not found.")
        );
        Project project = projectRepository.findById(createProjectMemberRequest.getProjectId()).orElseThrow(() ->
                new ProjectNotFoundException("Project of id: " + createProjectMemberRequest.getProjectId() + " not found")
        );

        if (project.getWorkspace() != null && workspaceMemberRepository != null) {
            boolean allowPersonalWsMembers = accessPolicyService != null
                    && accessPolicyService.getPolicy().allowPersonalWorkspaceProjectMembers();
            boolean autoEnrollOrg = accessPolicyService != null
                    && accessPolicyService.getPolicy().autoEnrollProjectMembersIntoOrg();

            if (project.getWorkspace().getWorkspaceType() == com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceType.PERSONAL) {
                if (!allowPersonalWsMembers && !project.getWorkspace().getOwner().getId().equals(user.getId())) {
                    throw new IllegalArgumentException("Cannot add other users to projects within a personal workspace");
                }
            } else if (project.getWorkspace().getWorkspaceType() == com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceType.ORGANIZATION) {
                boolean isOrgOwner = project.getWorkspace().getOwner().getId().equals(user.getId());
                boolean isOrgMember = workspaceMemberRepository.existsByWorkspaceIdAndUserIdAndStatus(
                        project.getWorkspace().getId(), user.getId(), com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMemberStatus.ACTIVE);
                if (!isOrgOwner && !isOrgMember) {
                    if (autoEnrollOrg) {
                        com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMember wm =
                                workspaceMemberRepository.findByWorkspaceIdAndUserId(project.getWorkspace().getId(), user.getId())
                                        .orElseGet(() -> {
                                            com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMember created =
                                                    new com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMember();
                                            created.setWorkspace(project.getWorkspace());
                                            created.setUser(user);
                                            created.setRole(com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceRole.MEMBER);
                                            return created;
                                        });
                        wm.setStatus(com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMemberStatus.ACTIVE);
                        workspaceMemberRepository.save(wm);
                    } else {
                        throw new IllegalArgumentException("User must be an active member of the organization before joining this project");
                    }
                }
            }
        }

        projectMember.setUser(user);
        projectMember.setProject(project);
        boolean memberExist = projectMemberRepository.existsByUserIdAndProjectId(user.getId(), project.getId());
        if (memberExist) {
            throw new ProjectMemberAlreadyExistException("Project Member of user: " + user.getId() + " already exist.");
        }
        projectMember.setProjectRole(createProjectMemberRequest.getProjectRole());
        ProjectMember savedMember = projectMemberRepository.save(projectMember);

        if (chatService != null) {
            try {
                chatService.announceMemberJoinedProject(
                        project,
                        user,
                        savedMember.getProjectRole() != null ? savedMember.getProjectRole().name() : "MEMBER"
                );
            } catch (Exception ignored) {
            }
        }

        if (eventPublisher != null) {
            eventPublisher.publishEvent(ProjectMemberAddedEvent.of(
                    savedMember.getId(),
                    project.getId(),
                    user.getId(),
                    savedMember.getProjectRole()
            ));
        }

        return returnGetProjectMemberResponse(savedMember);
    }

    /**
     * Retrieves a project membership using its unique ID.
     *
     * <p>
     * The method verifies that the project membership exists and converts the
     * entity into a {@link GetProjectMemberResponse}.
     * </p>
     *
     * <p>
     * Access is restricted to administrators and users who are authorized to
     * view the project associated with the membership.
     * </p>
     *
     * @param getByIdRequest request containing the project membership ID
     * @return the project member details
     * @throws ProjectMemberNotFoundException if the project membership does
     *                                        not exist
     * @apiNote This method is used by:
     * {@code GET /api/project-member/id?id={id}}
     */
    @PreAuthorize(
            "hasRole('ADMIN') or " +
                    "@projectMemberAuthorization.canViewMember(" +
                    "#getByIdRequest.id, authentication)"
    )
    @Transactional(readOnly = true)
    public GetProjectMemberResponse getMemberById(@P("getByIdRequest") GetByIdRequest getByIdRequest) {
        ProjectMember projectMember = projectMemberRepository.findById(getByIdRequest.getId()).orElseThrow(() -> new ProjectMemberNotFoundException("Project Member with id: " + getByIdRequest.getId() + " not found."));
        return returnGetProjectMemberResponse(projectMember);
    }

    /**
     * Retrieves the members belonging to a specific project using pagination.
     *
     * <p>
     * The method first verifies that the requested project exists and then
     * retrieves its project memberships using the supplied page number and
     * page size.
     * </p>
     *
     * <p>
     * The returned result includes both the project member data and pagination
     * metadata such as total elements, total pages, current page, and whether
     * the current page is the first or last page.
     * </p>
     *
     * <p>
     * Access is restricted to administrators and users who are authorized to
     * view the requested project.
     * </p>
     *
     * @param getByIdRequest request containing the project ID
     * @param page           zero-based page number
     * @param size           number of project members to return per page
     * @return paginated project member details
     * @throws ProjectNotFoundException if the requested project does not exist
     * @apiNote This method is used by:
     * {@code GET /api/project-member/project?id={id}&page={page}&size={size}}
     */
    @PreAuthorize(
            "hasRole('ADMIN') or " +
                    "@projectMemberAuthorization.canViewProject(" +
                    "#getByIdRequest.id, authentication)"
    )
    @Transactional(readOnly = true)
    public PageResponse<GetProjectMemberResponse> getMembersByProject(
            @P("getByIdRequest")
            GetByIdRequest getByIdRequest,
            int page,
            int size
    ) {
        projectRepository.findById(getByIdRequest.getId())
                .orElseThrow(() ->
                        new ProjectNotFoundException(
                                "Project of id: " +
                                        getByIdRequest.getId() +
                                        " not found."
                        )
                );

        Pageable pageable = PageRequest.of(page, size);

        Page<ProjectMember> projectMemberPage =
                projectMemberRepository.findByProjectId(
                        getByIdRequest.getId(),
                        pageable
                );

        return createPageResponse(projectMemberPage);
    }

    /**
     * Retrieves the projects in which a specific user is a member using
     * pagination.
     *
     * <p>
     * The method first verifies that the requested user exists and then
     * retrieves all project memberships associated with that user.
     * </p>
     *
     * <p>
     * Access is restricted to administrators or the user whose memberships
     * are being requested. This prevents users from retrieving another user's
     * project membership information.
     * </p>
     *
     * <p>
     * The result contains pagination metadata along with the project membership
     * details.
     * </p>
     *
     * @param getByIdRequest request containing the user ID
     * @param page           zero-based page number
     * @param size           number of project memberships to return per page
     * @return paginated project membership details for the requested user
     * @throws UserNotFoundException if the requested user does not exist
     * @apiNote This method is used by:
     * {@code GET /api/project-member/member?id={id}&page={page}&size={size}}
     */
    @PreAuthorize(
            "hasRole('ADMIN') or " +
                    "@userAuthorization.isCurrentUser(" +
                    "#getByIdRequest.id, authentication)"
    )
    @Transactional(readOnly = true)
    public PageResponse<GetProjectMemberResponse> getProjectsByUser(
            @P("getByIdRequest")
            GetByIdRequest getByIdRequest,
            int page,
            int size
    ) {
        User user = userRepository.findById(getByIdRequest.getId())
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User of id: " +
                                        getByIdRequest.getId() +
                                        " not found."
                        )
                );

        Pageable pageable = PageRequest.of(page, size);

        Page<ProjectMember> projectMemberPage =
                projectMemberRepository.findByUserId(
                        user.getId(),
                        pageable
                );

        return createPageResponse(projectMemberPage);
    }

    /**
     * Updates the project role of an existing project member.
     *
     * <p>
     * The method verifies that the project membership exists, updates its
     * project role, and persists the modified membership.
     * </p>
     *
     * <p>
     * Access is restricted to administrators and users who have permission
     * to manage the specified project membership.
     * </p>
     *
     * @param updateProjectMemberRoleRequest request containing the project
     *                                       membership ID and new project role
     * @return the updated project member details
     * @throws ProjectMemberNotFoundException if the requested project
     *                                        membership does not exist
     * @apiNote This method is used by:
     * {@code PUT /api/project-member/update-role}
     */
    @PreAuthorize(
            "hasRole('ADMIN') or " +
                    "@projectMemberAuthorization.canManageProjectMember(" +
                    "#updateProjectMemberRoleRequest.id, " +
                    "#updateProjectMemberRoleRequest.projectRole, " +
                    "authentication)"
    )
    @Transactional
    public GetProjectMemberResponse updateMemberRole(@P("updateProjectMemberRoleRequest") UpdateProjectMemberRoleRequest updateProjectMemberRoleRequest) {
        ProjectMember projectMember = projectMemberRepository.findById(updateProjectMemberRoleRequest.getId()).orElseThrow(() -> new ProjectMemberNotFoundException("Project member with id: " + updateProjectMemberRoleRequest.getId() + " not found."));
        projectMember.setProjectRole(updateProjectMemberRoleRequest.getProjectRole());
        projectMemberRepository.save(projectMember);
        return returnGetProjectMemberResponse(projectMember);
    }

    /**
     * Removes an existing member from a project.
     *
     * <p>
     * The method verifies that the requested project membership exists and
     * permanently removes it from the project.
     * </p>
     *
     * <p>
     * Access is restricted to administrators and users who have permission
     * to manage the specified project membership.
     * </p>
     *
     * @param deleteProjectMemberRequest request containing the project
     *                                   membership ID to remove
     * @return {@code true} when the project membership is successfully removed
     * @throws ProjectMemberNotFoundException if the requested project
     *                                        membership does not exist
     * @apiNote This method is used by:
     * {@code DELETE /api/project-member/remove}
     */
    @PreAuthorize(
            "hasRole('ADMIN') or " +
                    "@projectMemberAuthorization.canManageMember(" +
                    "#deleteProjectMemberRequest.id, authentication)"
    )
    @Transactional
    public boolean removeMember(@P("deleteProjectMemberRequest") DeleteProjectMemberRequest deleteProjectMemberRequest) {
        projectMemberRepository.delete(projectMemberRepository.findById(deleteProjectMemberRequest.getId()).orElseThrow(() -> new ProjectMemberNotFoundException("Project Member of id: " + deleteProjectMemberRequest.getId() + " not found.")));
        return true;
    }
}
