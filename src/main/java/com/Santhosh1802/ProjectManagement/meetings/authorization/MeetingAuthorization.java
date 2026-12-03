package com.Santhosh1802.ProjectManagement.meetings.authorization;

import com.Santhosh1802.ProjectManagement.meetings.entity.Meeting;
import com.Santhosh1802.ProjectManagement.meetings.repository.MeetingRepository;
import com.Santhosh1802.ProjectManagement.platform.security.SecurityUtil;
import com.Santhosh1802.ProjectManagement.projects.authorization.ProjectMemberAuthorization;
import com.Santhosh1802.ProjectManagement.workspace.entity.Workspace;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMember;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceMemberStatus;
import com.Santhosh1802.ProjectManagement.workspace.entity.WorkspaceRole;
import com.Santhosh1802.ProjectManagement.workspace.repository.WorkspaceMemberRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component("meetingAuthorization")
public class MeetingAuthorization {

    private final MeetingRepository meetingRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final ProjectMemberAuthorization projectMemberAuthorization;

    public MeetingAuthorization(
            MeetingRepository meetingRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            ProjectMemberAuthorization projectMemberAuthorization
    ) {
        this.meetingRepository = meetingRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.projectMemberAuthorization = projectMemberAuthorization;
    }

    public boolean canAccessMeeting(UUID meetingId, Authentication authentication) {
        if (!isAuthenticated(authentication) || meetingId == null) {
            return false;
        }
        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }
        Optional<Meeting> meetingOpt = meetingRepository.findById(meetingId);
        if (meetingOpt.isEmpty()) {
            return false;
        }
        return canAccessMeetingEntity(meetingOpt.get(), authentication);
    }

    public boolean canAccessMeetingEntity(Meeting meeting, Authentication authentication) {
        if (!isAuthenticated(authentication) || meeting == null) {
            return false;
        }
        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }
        String email = authentication.getName();
        if (meeting.getHost() != null && email.equalsIgnoreCase(meeting.getHost().getEmail())) {
            return true;
        }
        Workspace ws = meeting.getWorkspace();
        if (ws == null) {
            return false;
        }
        boolean inWorkspace = (ws.getOwner() != null && email.equalsIgnoreCase(ws.getOwner().getEmail()))
                || workspaceMemberRepository.findByWorkspaceIdAndUserEmail(ws.getId(), email)
                .map(m -> m.getStatus() == WorkspaceMemberStatus.ACTIVE)
                .orElse(false);

        if (!inWorkspace) {
            return false;
        }
        if (meeting.getProject() != null) {
            return projectMemberAuthorization.isMemberOfProject(meeting.getProject().getId(), authentication)
                    || isWorkspaceAdmin(ws, email);
        }
        return true;
    }

    public boolean canModerateMeeting(UUID meetingId, Authentication authentication) {
        if (!isAuthenticated(authentication) || meetingId == null) {
            return false;
        }
        if (SecurityUtil.isAdmin(authentication)) {
            return true;
        }
        Optional<Meeting> meetingOpt = meetingRepository.findById(meetingId);
        if (meetingOpt.isEmpty()) {
            return false;
        }
        Meeting meeting = meetingOpt.get();
        String email = authentication.getName();
        if (meeting.getHost() != null && email.equalsIgnoreCase(meeting.getHost().getEmail())) {
            return true;
        }
        return isWorkspaceAdmin(meeting.getWorkspace(), email);
    }

    private boolean isWorkspaceAdmin(Workspace ws, String email) {
        if (ws == null || email == null) {
            return false;
        }
        if (ws.getOwner() != null && email.equalsIgnoreCase(ws.getOwner().getEmail())) {
            return true;
        }
        Optional<WorkspaceMember> memberOpt = workspaceMemberRepository
                .findByWorkspaceIdAndUserEmail(ws.getId(), email);
        return memberOpt.isPresent()
                && memberOpt.get().getStatus() == WorkspaceMemberStatus.ACTIVE
                && (memberOpt.get().getRole() == WorkspaceRole.OWNER
                || memberOpt.get().getRole() == WorkspaceRole.ADMIN);
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getName());
    }
}
