package com.atomquest.portal.service;

import com.atomquest.portal.config.AtomQuestProperties;
import com.atomquest.portal.dto.escalation.EscalationLogResponse;
import com.atomquest.portal.dto.escalation.EscalationRuleRequest;
import com.atomquest.portal.dto.escalation.EscalationRuleResponse;
import com.atomquest.portal.dto.escalation.EscalationRunResponse;
import com.atomquest.portal.exception.ApiException;
import com.atomquest.portal.model.Cycle;
import com.atomquest.portal.model.EscalationLog;
import com.atomquest.portal.model.EscalationRule;
import com.atomquest.portal.model.Goal;
import com.atomquest.portal.model.User;
import com.atomquest.portal.model.enums.EscalationRuleType;
import com.atomquest.portal.model.enums.GoalStatus;
import com.atomquest.portal.model.enums.NotificationTarget;
import com.atomquest.portal.model.enums.Quarter;
import com.atomquest.portal.model.enums.Role;
import com.atomquest.portal.repository.CheckInRepository;
import com.atomquest.portal.repository.CycleRepository;
import com.atomquest.portal.repository.EscalationLogRepository;
import com.atomquest.portal.repository.EscalationRuleRepository;
import com.atomquest.portal.repository.GoalRepository;
import com.atomquest.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class EscalationService {

    private final EscalationRuleRepository ruleRepository;
    private final EscalationLogRepository logRepository;
    private final CycleRepository cycleRepository;
    private final GoalRepository goalRepository;
    private final UserRepository userRepository;
    private final CheckInRepository checkInRepository;
    private final NotificationService notificationService;
    private final WebSocketNotificationService webSocketNotificationService;
    private final AtomQuestProperties properties;

    @Transactional(readOnly = true)
    public List<EscalationRuleResponse> listRules() {
        return ruleRepository.findAll().stream().map(this::toRuleResponse).toList();
    }

    public EscalationRuleResponse createRule(EscalationRuleRequest request) {
        EscalationRule rule = EscalationRule.builder()
                .ruleType(request.ruleType())
                .thresholdDays(request.thresholdDays())
                .notificationTarget(request.notificationTarget())
                .active(request.active() == null || request.active())
                .build();
        return toRuleResponse(ruleRepository.save(rule));
    }

    public void deleteRule(UUID id) {
        if (!ruleRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Rule not found");
        }
        ruleRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<EscalationLogResponse> listLogs(Integer limit) {
        List<EscalationLog> logs = logRepository.findAllByOrderBySentAtDesc();
        if (limit != null && limit > 0) {
            logs = logs.stream().limit(limit).toList();
        }
        return logs.stream().map(this::toLogResponse).toList();
    }

    public EscalationLogResponse resolveLog(UUID logId) {
        EscalationLog log = logRepository.findById(logId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Log not found"));
        log.setResolvedAt(Instant.now());
        return toLogResponse(logRepository.save(log));
    }

    public EscalationRunResponse runAllEscalations() {
        Cycle cycle = cycleRepository.findByActiveTrue().orElse(null);
        if (cycle == null) {
            return new EscalationRunResponse(0, 0);
        }
        List<EscalationRule> rules = ruleRepository.findByActiveTrue();
        int created = 0;
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        for (EscalationRule rule : rules) {
            created += evaluateRule(rule, cycle, today);
        }
        return new EscalationRunResponse(rules.size(), created);
    }

    private int evaluateRule(EscalationRule rule, Cycle cycle, LocalDate today) {
        return switch (rule.getRuleType()) {
            case GOAL_NOT_SUBMITTED -> evaluateGoalNotSubmitted(rule, cycle, today);
            case GOAL_NOT_APPROVED -> evaluateGoalNotApproved(rule, cycle, today);
            case CHECKIN_NOT_DONE -> evaluateCheckinNotDone(rule, cycle, today);
        };
    }

    private int evaluateGoalNotSubmitted(EscalationRule rule, Cycle cycle, LocalDate today) {
        if (today.isBefore(cycle.getGoalSettingOpen().plusDays(rule.getThresholdDays()))) {
            return 0;
        }
        int created = 0;
        for (User employee : userRepository.findByRole(Role.EMPLOYEE)) {
            List<Goal> goals = goalRepository.findByEmployee_IdAndCycle_IdOrderByCreatedAtAsc(
                    employee.getId(), cycle.getId());
            boolean hasSubmitted = goals.stream().anyMatch(g ->
                    g.getStatus() == GoalStatus.SUBMITTED
                            || g.getStatus() == GoalStatus.LOCKED
                            || g.getStatus() == GoalStatus.APPROVED);
            if (!hasSubmitted && goals.isEmpty() || goals.stream().allMatch(g -> g.getStatus() == GoalStatus.DRAFT)) {
                User target = resolveTarget(rule.getNotificationTarget(), employee);
                if (target != null && createEscalation(rule, target, employee.getFullName() + " has not submitted goals")) {
                    created++;
                }
            }
        }
        return created;
    }

    private int evaluateGoalNotApproved(EscalationRule rule, Cycle cycle, LocalDate today) {
        int created = 0;
        for (Goal goal : goalRepository.findByCycle_IdAndStatus(cycle.getId(), GoalStatus.SUBMITTED)) {
            long days = ChronoUnit.DAYS.between(goal.getUpdatedAt().atZone(ZoneOffset.UTC).toLocalDate(), today);
            if (days >= rule.getThresholdDays()) {
                User employee = goal.getEmployee();
                User target = resolveTarget(rule.getNotificationTarget(), employee);
                if (target != null && createEscalation(rule, target,
                        "Goal '%s' pending approval for %d days".formatted(goal.getTitle(), days))) {
                    created++;
                }
            }
        }
        return created;
    }

    private int evaluateCheckinNotDone(EscalationRule rule, Cycle cycle, LocalDate today) {
        Quarter quarter = CycleService.activeQuarter(cycle, today);
        LocalDate open = CycleService.quarterOpenDate(cycle, quarter);
        if (today.isBefore(open.plusDays(rule.getThresholdDays()))) {
            return 0;
        }
        int created = 0;
        for (Goal goal : goalRepository.findByCycle_IdAndStatus(cycle.getId(), GoalStatus.LOCKED)) {
            if (checkInRepository.findByGoal_IdAndQuarter(goal.getId(), quarter).isEmpty()) {
                User employee = goal.getEmployee();
                User target = resolveTarget(rule.getNotificationTarget(), employee);
                if (target != null && createEscalation(rule, target,
                        "%s check-in missing for '%s'".formatted(quarter.getValue(), goal.getTitle()))) {
                    created++;
                }
            }
        }
        return created;
    }

    private User resolveTarget(NotificationTarget target, User employee) {
        return switch (target) {
            case EMPLOYEE -> employee;
            case MANAGER -> employee.getManager();
            case HR -> userRepository.findByRole(Role.ADMIN).stream().findFirst().orElse(null);
        };
    }

    private boolean createEscalation(EscalationRule rule, User target, String message) {
        if (logRepository.existsByRule_IdAndTargetUser_IdAndResolvedAtIsNull(rule.getId(), target.getId())) {
            return false;
        }
        EscalationLog log = EscalationLog.builder()
                .rule(rule)
                .targetUser(target)
                .message(message)
                .sentAt(Instant.now())
                .build();
        logRepository.save(log);

        String deepLink = properties.getAppBaseUrl() + "/employee/checkins";
        notificationService.sendEscalationEmail(target.getEmail(), message, deepLink);
        if (target.getRole() == Role.ADMIN) {
            webSocketNotificationService.notifyEscalationTriggered(
                    target.getId(), message, rule.getRuleType().getValue());
        }
        return true;
    }

    private EscalationRuleResponse toRuleResponse(EscalationRule rule) {
        return new EscalationRuleResponse(
                rule.getId(),
                rule.getRuleType(),
                rule.getThresholdDays(),
                rule.getNotificationTarget(),
                rule.isActive());
    }

    private EscalationLogResponse toLogResponse(EscalationLog log) {
        return new EscalationLogResponse(
                log.getId(),
                log.getRule().getId(),
                log.getTargetUser().getId(),
                log.getTargetUser().getFullName(),
                log.getMessage(),
                log.getSentAt(),
                log.getResolvedAt());
    }
}
