package com.atomquest.portal.service;

import com.atomquest.portal.dto.admin.UnlockGoalRequest;
import com.atomquest.portal.dto.admin.UnlockGoalResponse;
import com.atomquest.portal.config.AtomQuestProperties;
import com.atomquest.portal.dto.approval.ApproveAllResponse;
import com.atomquest.portal.dto.approval.GoalInlineEditRequest;
import com.atomquest.portal.dto.approval.ReturnGoalRequest;
import com.atomquest.portal.dto.approval.TeamMemberSummary;
import com.atomquest.portal.exception.ApiException;
import com.atomquest.portal.mapper.GoalMapper;
import com.atomquest.portal.model.AuditLog;
import com.atomquest.portal.model.Goal;
import com.atomquest.portal.model.User;
import com.atomquest.portal.model.enums.GoalStatus;
import com.atomquest.portal.model.enums.Role;
import com.atomquest.portal.repository.AuditLogRepository;
import com.atomquest.portal.repository.GoalRepository;
import com.atomquest.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class ApprovalService {

    private final GoalRepository goalRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;
    private final BlockchainService blockchainService;
    private final WebSocketNotificationService notificationService;
    private final NotificationService emailNotificationService;
    private final AtomQuestProperties properties;

    @Transactional(readOnly = true)
    public Goal getGoalForManager(UUID goalId, User manager) {
        Goal goal = goalRepository.findById(goalId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Goal not found"));

        User employee = goal.getEmployee();
        if (employee == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Employee not found");
        }

        if (manager.getRole() == Role.ADMIN) {
            return goal;
        }

        if (manager.getRole() != Role.MANAGER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Manager access required");
        }

        boolean isDirectReport = employee.getManager() != null
                && employee.getManager().getId().equals(manager.getId());
        boolean isOwnGoal = employee.getId().equals(manager.getId());
        if (!isDirectReport && !isOwnGoal) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not a direct report");
        }

        return goal;
    }

    public Goal inlineEditGoal(UUID goalId, User manager, GoalInlineEditRequest request) {
        Goal goal = getGoalForManager(goalId, manager);

        if (goal.getStatus() != GoalStatus.SUBMITTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only submitted goals can be edited during approval");
        }
        if (goal.isShared()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Shared goals cannot be inline-edited by manager");
        }

        List<FieldChange> changes = new ArrayList<>();
        if (request.targetValue() != null && !Objects.equals(goal.getTargetValue(), request.targetValue())) {
            changes.add(new FieldChange("target_value", goal.getTargetValue(), request.targetValue()));
            goal.setTargetValue(request.targetValue());
        }
        if (request.targetDate() != null && !Objects.equals(goal.getTargetDate(), request.targetDate())) {
            changes.add(new FieldChange("target_date", goal.getTargetDate(), request.targetDate()));
            goal.setTargetDate(request.targetDate());
        }
        if (request.weightage() != null && !Objects.equals(goal.getWeightage(), request.weightage())) {
            changes.add(new FieldChange("weightage", goal.getWeightage(), request.weightage()));
            goal.setWeightage(request.weightage());
        }

        Goal saved = goalRepository.save(goal);
        for (FieldChange change : changes) {
            auditService.recordChange(
                    goal.getId(),
                    manager.getId(),
                    "manager_inline_edit",
                    change.field(),
                    stringValue(change.oldValue()),
                    stringValue(change.newValue()),
                    true);
        }
        return saved;
    }

    /**
     * Submitted → Locked. Anchors goal state on blockchain when configured.
     */
    public Goal approveGoal(UUID goalId, User manager) {
        Goal goal = getGoalForManager(goalId, manager);

        if (goal.getStatus() != GoalStatus.SUBMITTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only submitted goals can be approved");
        }

        boolean wasUnlocked = auditLogRepository.countByGoal_IdAndChangeType(goal.getId(), "admin_unlock") > 0;

        GoalService.assertTransition(goal.getStatus(), GoalStatus.LOCKED);
        lockAndPublish(goal);

        if (wasUnlocked) {
            auditService.recordChange(
                    goal.getId(),
                    manager.getId(),
                    "manager_re_approval",
                    "status",
                    "submitted",
                    "locked",
                    true);
        }

        Goal saved = goalRepository.save(goal);
        notificationService.notifyGoalApproved(saved, saved.getEmployee(), manager);
        String deepLink = appLink("/employee/goals");
        User employee = saved.getEmployee();
        emailNotificationService.sendGoalApprovedEmail(
                employee.getEmail(), saved.getTitle(), manager.getFullName(), deepLink);
        emailNotificationService.sendGoalApprovedTeams(saved.getTitle(), manager.getFullName(), deepLink);
        return saved;
    }

    /**
     * Submitted → Draft with manager feedback.
     */
    public Goal returnGoal(UUID goalId, User manager, ReturnGoalRequest request) {
        Goal goal = getGoalForManager(goalId, manager);

        if (goal.getStatus() != GoalStatus.SUBMITTED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only submitted goals can be returned");
        }

        GoalService.assertTransition(goal.getStatus(), GoalStatus.DRAFT);
        goal.setStatus(GoalStatus.DRAFT);
        goal.setManagerReturnComment(request.comment());

        Goal saved = goalRepository.save(goal);
        notificationService.notifyGoalReturned(saved, saved.getEmployee(), manager, request.comment());
        User employee = saved.getEmployee();
        String deepLink = appLink("/employee/goals");
        emailNotificationService.sendGoalReturnedEmail(
                employee.getEmail(), saved.getTitle(), request.comment(), deepLink);
        emailNotificationService.sendGoalReturnedTeams(saved.getTitle(), deepLink);
        return saved;
    }

    public ApproveAllResponse approveAllForEmployee(UUID employeeId, UUID cycleId, User manager) {
        User employee = userRepository.findById(employeeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));

        if (manager.getRole() == Role.MANAGER
                && (employee.getManager() == null || !employee.getManager().getId().equals(manager.getId()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not a direct report");
        }

        List<Goal> goals = goalRepository.findByEmployee_IdAndCycle_IdAndStatusOrderByCreatedAtAsc(
                employeeId, cycleId, GoalStatus.SUBMITTED);

        if (goals.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No submitted goals to approve");
        }

        for (Goal goal : goals) {
            GoalService.assertTransition(goal.getStatus(), GoalStatus.LOCKED);
            lockAndPublish(goal);
        }
        List<Goal> saved = goalRepository.saveAll(goals);

        notificationService.notifyGoalsBulkApproved(employee, manager, saved.size(), cycleId);
        String deepLink = appLink("/employee/goals");
        emailNotificationService.sendBulkApprovedEmail(
                employee.getEmail(), saved.size(), manager.getFullName(), deepLink);

        return new ApproveAllResponse(
                saved.size(),
                saved.stream().map(GoalMapper::toResponse).toList());
    }

    /**
     * Admin unlock: Locked → Draft with mandatory audit trail.
     */
    public UnlockGoalResponse unlockGoal(UUID goalId, User admin, UnlockGoalRequest request) {
        if (admin.getRole() != Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Insufficient permissions");
        }

        Goal goal = goalRepository.findById(goalId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Goal not found"));

        if (goal.getStatus() != GoalStatus.LOCKED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Goal is not locked");
        }

        GoalService.assertTransition(goal.getStatus(), GoalStatus.DRAFT);
        String oldStatus = goal.getStatus().getValue();
        goal.setStatus(GoalStatus.DRAFT);
        goal.setLockedAt(null);
        goal.setBlockchainVerified(false);
        goalRepository.save(goal);

        AuditLog audit = AuditLog.builder()
                .goal(goal)
                .changedBy(admin)
                .changeType("admin_unlock")
                .fieldChanged("status")
                .oldValue(oldStatus)
                .newValue("draft (reason: %s)".formatted(request.reason()))
                .timestamp(Instant.now())
                .build();
        auditLogRepository.save(audit);

        String txHash = null;
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("goal_id", goal.getId().toString());
            payload.put("change_type", "admin_unlock");
            payload.put("reason", request.reason());
            payload.put("timestamp", Instant.now().toString());

            String auditHash = blockchainService.hashAuditPayload(payload);
            txHash = blockchainService.publishHash(goal.getId(), auditHash);
            audit.setBlockchainTxHash(txHash);
            auditLogRepository.save(audit);
        } catch (Exception ex) {
            log.error("Audit blockchain publish failed for admin unlock on goal {}", goalId, ex);
        }

        return new UnlockGoalResponse(GoalMapper.toResponse(goal), audit.getId(), txHash);
    }

    @Transactional(readOnly = true)
    public List<TeamMemberSummary> getTeamSummary(User manager, UUID cycleId) {
        List<User> employees;
        if (manager.getRole() == Role.ADMIN) {
            employees = userRepository.findByRole(Role.EMPLOYEE);
        } else if (manager.getRole() == Role.MANAGER) {
            employees = userRepository.findByManager_Id(manager.getId());
        } else {
            throw new ApiException(HttpStatus.FORBIDDEN, "Manager access required");
        }

        List<TeamMemberSummary> summary = new ArrayList<>();
        for (User employee : employees) {
            List<Goal> goals = goalRepository.findByEmployee_IdAndCycle_IdOrderByCreatedAtAsc(
                    employee.getId(), cycleId);
            int submitted = 0;
            int locked = 0;
            int draft = 0;
            int returned = 0;
            for (Goal g : goals) {
                switch (g.getStatus()) {
                    case SUBMITTED -> submitted++;
                    case LOCKED, APPROVED -> locked++;
                    case DRAFT -> {
                        if (g.getManagerReturnComment() != null && !g.getManagerReturnComment().isBlank()) {
                            returned++;
                        } else {
                            draft++;
                        }
                    }
                    default -> {
                    }
                }
            }
            summary.add(new TeamMemberSummary(
                    employee.getId(),
                    employee.getFullName(),
                    employee.getDepartment(),
                    goals.size(),
                    submitted,
                    locked,
                    draft,
                    returned,
                    submitted));
        }
        return summary;
    }

    @Transactional(readOnly = true)
    public List<Goal> getEmployeeGoals(User manager, UUID employeeId, UUID cycleId, GoalStatus statusFilter) {
        User employee = userRepository.findById(employeeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
        if (manager.getRole() == Role.MANAGER
                && (employee.getManager() == null || !employee.getManager().getId().equals(manager.getId()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not a direct report");
        }
        return statusFilter == null
                ? goalRepository.findByEmployee_IdAndCycle_IdOrderByCreatedAtAsc(employeeId, cycleId)
                : goalRepository.findByEmployee_IdAndCycle_IdAndStatusOrderByCreatedAtAsc(
                        employeeId, cycleId, statusFilter);
    }

    @Transactional(readOnly = true)
    public List<Goal> getTeamGoals(User manager, UUID cycleId, GoalStatus statusFilter) {
        List<User> employees;
        if (manager.getRole() == Role.ADMIN) {
            employees = userRepository.findByRole(Role.EMPLOYEE);
        } else {
            employees = userRepository.findByManager_Id(manager.getId());
        }

        if (employees.isEmpty()) {
            return List.of();
        }

        List<Goal> goals = new ArrayList<>();
        for (User employee : employees) {
            List<Goal> employeeGoals = statusFilter == null
                    ? goalRepository.findByEmployee_IdAndCycle_IdOrderByCreatedAtAsc(employee.getId(), cycleId)
                    : goalRepository.findByEmployee_IdAndCycle_IdAndStatusOrderByCreatedAtAsc(
                            employee.getId(), cycleId, statusFilter);
            goals.addAll(employeeGoals);
        }
        return goals;
    }

    private String appLink(String path) {
        String base = properties.getAppBaseUrl();
        if (base.endsWith("/")) {
            return base.substring(0, base.length() - 1) + path;
        }
        return base + path;
    }

    private void lockAndPublish(Goal goal) {
        goal.setStatus(GoalStatus.LOCKED);
        goal.setLockedAt(Instant.now());
        goal.setManagerReturnComment(null);

        try {
            String dataHash = blockchainService.hashGoalState(goal);
            String txHash = blockchainService.publishHash(goal.getId(), dataHash);
            goal.setBlockchainTxHash(txHash);
            goal.setBlockchainVerified(true);
        } catch (Exception ex) {
            log.error("Blockchain publish failed for goal {}", goal.getId(), ex);
            goal.setBlockchainVerified(false);
        }
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private record FieldChange(String field, Object oldValue, Object newValue) {
    }
}
