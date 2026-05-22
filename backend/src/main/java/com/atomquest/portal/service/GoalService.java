package com.atomquest.portal.service;

import com.atomquest.portal.dto.goal.GoalCreateRequest;
import com.atomquest.portal.dto.goal.GoalSubmitResponse;
import com.atomquest.portal.dto.goal.GoalUpdateRequest;
import com.atomquest.portal.dto.goal.GoalValidationResponse;
import com.atomquest.portal.dto.goal.ValidationErrorDetail;
import com.atomquest.portal.exception.ApiException;
import com.atomquest.portal.config.AtomQuestProperties;
import com.atomquest.portal.mapper.GoalMapper;
import com.atomquest.portal.model.Cycle;
import com.atomquest.portal.model.Goal;
import com.atomquest.portal.model.User;
import com.atomquest.portal.model.enums.GoalStatus;
import com.atomquest.portal.model.enums.Role;
import com.atomquest.portal.model.enums.UoMType;
import com.atomquest.portal.repository.AuditLogRepository;
import com.atomquest.portal.repository.CycleRepository;
import com.atomquest.portal.repository.GoalRepository;
import com.atomquest.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class GoalService {

    public static final double MIN_WEIGHTAGE = 10.0;
    public static final int MAX_GOALS = 8;
    public static final double REQUIRED_TOTAL_WEIGHTAGE = 100.0;
    private static final double WEIGHTAGE_TOLERANCE = 0.01;

    private final GoalRepository goalRepository;
    private final CycleRepository cycleRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuditService auditService;
    private final WebSocketNotificationService notificationService;
    private final NotificationService emailNotificationService;
    private final AtomQuestProperties properties;

    @Transactional(readOnly = true)
    public List<Goal> getEmployeeGoals(UUID employeeId, UUID cycleId) {
        return goalRepository.findByEmployee_IdAndCycle_IdOrderByCreatedAtAsc(employeeId, cycleId);
    }

    @Transactional(readOnly = true)
    public List<Goal> getEmployeeGoals(UUID employeeId, UUID cycleId, List<GoalStatus> statuses) {
        return goalRepository.findByEmployee_IdAndCycle_IdAndStatusInOrderByCreatedAtAsc(
                employeeId, cycleId, statuses);
    }

    /**
     * Mirrors {@code goal_service.validate_goals_for_submission}.
     */
    @Transactional(readOnly = true)
    public GoalValidationResponse validateGoalsForSubmission(UUID employeeId, UUID cycleId) {
        List<Goal> allGoals = getEmployeeGoals(employeeId, cycleId);
        List<ValidationErrorDetail> errors = new ArrayList<>();

        if (allGoals.isEmpty()) {
            errors.add(new ValidationErrorDetail("goals", "At least one goal is required to submit"));
        }

        if (allGoals.size() > MAX_GOALS) {
            errors.add(new ValidationErrorDetail(
                    "goals",
                    "Maximum %d goals allowed per cycle (found %d)".formatted(MAX_GOALS, allGoals.size())));
        }

        double total = allGoals.stream().mapToDouble(Goal::getWeightage).sum();
        if (Math.abs(total - REQUIRED_TOTAL_WEIGHTAGE) > WEIGHTAGE_TOLERANCE) {
            errors.add(new ValidationErrorDetail(
                    "weightage",
                    "Total weightage must be exactly 100% (current: " + trimWeight(total) + "%)"));
        }

        for (Goal goal : allGoals) {
            if (goal.getWeightage() < MIN_WEIGHTAGE) {
                errors.add(new ValidationErrorDetail(
                        "goal.%s.weightage".formatted(goal.getId()),
                        "Goal '%s' weightage must be at least %s%%".formatted(goal.getTitle(), MIN_WEIGHTAGE)));
            }
        }

        boolean hasDraftGoals = allGoals.stream().anyMatch(goal -> goal.getStatus() == GoalStatus.DRAFT);
        if (!hasDraftGoals && !allGoals.isEmpty()) {
            errors.add(new ValidationErrorDetail("status", "No draft goals available to submit"));
        }

        return new GoalValidationResponse(errors.isEmpty(), total, errors);
    }

    @Transactional(readOnly = true)
    public List<Goal> listGoals(User currentUser, UUID cycleId, UUID employeeId) {
        UUID targetId = employeeId != null ? employeeId : currentUser.getId();
        authorizeGoalListAccess(currentUser, targetId);
        return getEmployeeGoals(targetId, cycleId);
    }

    public Goal createGoal(User currentUser, GoalCreateRequest request) {
        Cycle cycle = cycleRepository.findById(request.cycleId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Cycle not found"));

        long existingCount = goalRepository.countByEmployee_IdAndCycle_Id(currentUser.getId(), request.cycleId());
        if (existingCount >= MAX_GOALS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Maximum 8 goals per cycle");
        }

        Goal goal = Goal.builder()
                .employee(currentUser)
                .cycle(cycle)
                .thrustArea(request.thrustArea())
                .title(request.title())
                .description(request.description())
                .uomType(request.uomType())
                .targetValue(request.targetValue())
                .targetDate(request.targetDate())
                .weightage(request.weightage())
                .status(GoalStatus.DRAFT)
                .build();

        return goalRepository.save(goal);
    }

    public Goal updateGoal(User currentUser, UUID goalId, GoalUpdateRequest request) {
        Goal goal = goalRepository.findById(goalId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Goal not found"));

        if (!goal.getEmployee().getId().equals(currentUser.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your goal");
        }

        if (goal.isShared()) {
            if (hasNonWeightageUpdates(request)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Shared goals: only weightage can be changed");
            }
            if (request.weightage() != null) {
                goal.setWeightage(request.weightage());
            }
            return goalRepository.save(goal);
        }

        ensureEditable(goal);

        boolean wasEverLocked = auditLogRepository.countByGoal_IdAndChangeType(goal.getId(), "admin_unlock") > 0;
        List<FieldChange> changes = applyUpdates(goal, request, wasEverLocked);

        Goal saved = goalRepository.save(goal);
        for (FieldChange change : changes) {
            auditService.recordChange(
                    goal.getId(),
                    currentUser.getId(),
                    "employee_edit_after_unlock",
                    change.field(),
                    change.oldValue(),
                    change.newValue(),
                    true);
        }
        return saved;
    }

    public void deleteGoal(User currentUser, UUID goalId) {
        Goal goal = goalRepository.findById(goalId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Goal not found"));

        if (!goal.getEmployee().getId().equals(currentUser.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your goal");
        }

        ensureEditable(goal);
        goalRepository.delete(goal);
    }

    /**
     * Draft → Submitted transition after server-side validation passes.
     */
    public GoalSubmitResponse submitAllGoals(User currentUser, UUID cycleId) {
        GoalValidationResponse validation = validateGoalsForSubmission(currentUser.getId(), cycleId);
        if (!validation.valid()) {
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("message", "Validation failed");
            detail.put("errors", validation.errors());
            throw new ApiException(HttpStatus.BAD_REQUEST, detail);
        }

        List<Goal> draftGoals = getEmployeeGoals(
                currentUser.getId(), cycleId, List.of(GoalStatus.DRAFT));

        for (Goal goal : draftGoals) {
            assertTransition(goal.getStatus(), GoalStatus.SUBMITTED);
            goal.setStatus(GoalStatus.SUBMITTED);
        }
        goalRepository.saveAll(draftGoals);

        for (Goal goal : draftGoals) {
            notificationService.notifyGoalSubmitted(goal, currentUser);
            if (currentUser.getManager() != null) {
                String deepLink = appLink("/manager/approvals");
                User manager = currentUser.getManager();
                emailNotificationService.sendGoalSubmittedEmail(
                        manager.getEmail(), currentUser.getFullName(), deepLink);
                emailNotificationService.sendGoalSubmittedTeams(
                        manager.getFullName(), currentUser.getFullName(), deepLink);
            }
        }

        return new GoalSubmitResponse(
                draftGoals.size(),
                "Successfully submitted %d goal(s)".formatted(draftGoals.size()));
    }

    public static void assertTransition(GoalStatus current, GoalStatus next) {
        boolean allowed = switch (current) {
            case DRAFT -> next == GoalStatus.SUBMITTED;
            case SUBMITTED -> next == GoalStatus.LOCKED || next == GoalStatus.DRAFT;
            case LOCKED -> next == GoalStatus.DRAFT;
            default -> false;
        };
        if (!allowed) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status transition from %s to %s".formatted(current.getValue(), next.getValue()));
        }
    }

    public static void ensureEditable(Goal goal) {
        if (goal.getStatus() == GoalStatus.LOCKED || goal.getStatus() == GoalStatus.APPROVED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Goal is locked");
        }
    }

    public static double computeCheckinScore(
            UoMType uomType,
            Double targetValue,
            LocalDate targetDate,
            Double actualValue,
            LocalDate completionDate,
            LocalDate asOf
    ) {
        LocalDate effectiveAsOf = asOf != null ? asOf : LocalDate.now(ZoneOffset.UTC);

        return switch (uomType) {
            case NUMERIC_MIN -> {
                if (targetValue == null || targetValue == 0 || actualValue == null) {
                    yield 0.0;
                }
                yield actualValue / targetValue;
            }
            case NUMERIC_MAX -> {
                if (targetValue == null || actualValue == null) {
                    yield 0.0;
                }
                if (actualValue == 0) {
                    yield 1.0;
                }
                yield targetValue / actualValue;
            }
            case TIMELINE -> {
                if (completionDate == null || targetDate == null) {
                    yield 0.0;
                }
                if (!completionDate.isAfter(targetDate)) {
                    yield 1.0;
                }
                long daysLate = completionDate.toEpochDay() - targetDate.toEpochDay();
                yield Math.max(0.0, 1.0 - daysLate / 30.0);
            }
            case ZERO -> {
                if (actualValue == null) {
                    yield 0.0;
                }
                yield actualValue == 0 ? 1.0 : 0.0;
            }
        };
    }

    public static double capScoreForDisplay(double score) {
        return Math.min(score, 1.0);
    }

    private String appLink(String path) {
        String base = properties.getAppBaseUrl();
        if (base.endsWith("/")) {
            return base.substring(0, base.length() - 1) + path;
        }
        return base + path;
    }

    private void authorizeGoalListAccess(User currentUser, UUID targetId) {
        if (currentUser.getRole() == Role.EMPLOYEE && !targetId.equals(currentUser.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if (currentUser.getRole() == Role.MANAGER && !targetId.equals(currentUser.getId())) {
            User report = userRepository.findById(targetId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Employee not found"));
            if (report.getManager() == null || !report.getManager().getId().equals(currentUser.getId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Not a direct report");
            }
        }
    }

    private boolean hasNonWeightageUpdates(GoalUpdateRequest request) {
        return request.thrustArea() != null
                || request.title() != null
                || request.description() != null
                || request.uomType() != null
                || request.targetValue() != null
                || request.targetDate() != null;
    }

    private List<FieldChange> applyUpdates(Goal goal, GoalUpdateRequest request, boolean trackChanges) {
        List<FieldChange> changes = new ArrayList<>();

        if (request.thrustArea() != null && !Objects.equals(goal.getThrustArea(), request.thrustArea())) {
            trackChange(changes, trackChanges, "thrust_area", goal.getThrustArea(), request.thrustArea());
            goal.setThrustArea(request.thrustArea());
        }
        if (request.title() != null && !Objects.equals(goal.getTitle(), request.title())) {
            trackChange(changes, trackChanges, "title", goal.getTitle(), request.title());
            goal.setTitle(request.title());
        }
        if (request.description() != null && !Objects.equals(goal.getDescription(), request.description())) {
            trackChange(changes, trackChanges, "description", goal.getDescription(), request.description());
            goal.setDescription(request.description());
        }
        if (request.uomType() != null && goal.getUomType() != request.uomType()) {
            trackChange(changes, trackChanges, "uom_type", goal.getUomType().getValue(), request.uomType().getValue());
            goal.setUomType(request.uomType());
        }
        if (request.targetValue() != null && !Objects.equals(goal.getTargetValue(), request.targetValue())) {
            trackChange(changes, trackChanges, "target_value", goal.getTargetValue(), request.targetValue());
            goal.setTargetValue(request.targetValue());
        }
        if (request.targetDate() != null && !Objects.equals(goal.getTargetDate(), request.targetDate())) {
            trackChange(changes, trackChanges, "target_date", goal.getTargetDate(), request.targetDate());
            goal.setTargetDate(request.targetDate());
        }
        if (request.weightage() != null && !Objects.equals(goal.getWeightage(), request.weightage())) {
            trackChange(changes, trackChanges, "weightage", goal.getWeightage(), request.weightage());
            goal.setWeightage(request.weightage());
        }

        return changes;
    }

    private void trackChange(
            List<FieldChange> changes,
            boolean trackChanges,
            String field,
            Object oldValue,
            Object newValue
    ) {
        if (trackChanges) {
            changes.add(new FieldChange(field, String.valueOf(oldValue), String.valueOf(newValue)));
        }
    }

    private static String trimWeight(double total) {
        if (total == Math.rint(total)) {
            return String.valueOf((long) total);
        }
        return String.valueOf(total);
    }

    private record FieldChange(String field, String oldValue, String newValue) {
    }
}
