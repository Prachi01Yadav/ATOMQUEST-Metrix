package com.atomquest.portal.service;

import com.atomquest.portal.dto.admin.AuditLogResponse;
import com.atomquest.portal.dto.admin.LockedGoalSummary;
import com.atomquest.portal.dto.admin.UnlockGoalRequest;
import com.atomquest.portal.dto.admin.UnlockGoalResponse;
import com.atomquest.portal.model.AuditLog;
import com.atomquest.portal.model.Goal;
import com.atomquest.portal.model.User;
import com.atomquest.portal.model.enums.GoalStatus;
import com.atomquest.portal.repository.AuditLogRepository;
import com.atomquest.portal.repository.GoalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminService {

    private final AuditLogRepository auditLogRepository;
    private final GoalRepository goalRepository;
    private final ApprovalService approvalService;

    public List<AuditLogResponse> listAuditLogs(Integer limit) {
        List<AuditLog> logs = auditLogRepository.findAllByOrderByTimestampDesc();
        if (limit != null && limit > 0) {
            logs = logs.stream().limit(limit).toList();
        }
        return logs.stream().map(this::toAuditResponse).toList();
    }

    public List<LockedGoalSummary> listLockedGoals() {
        return goalRepository.findByStatus(GoalStatus.LOCKED).stream()
                .map(goal -> new LockedGoalSummary(
                        goal.getId(),
                        goal.getTitle(),
                        goal.getEmployee().getFullName(),
                        goal.getEmployee().getDepartment(),
                        goal.getWeightage(),
                        goal.getLockedAt()))
                .toList();
    }

    @Transactional
    public UnlockGoalResponse unlockGoal(java.util.UUID goalId, User admin, UnlockGoalRequest request) {
        return approvalService.unlockGoal(goalId, admin, request);
    }

    private AuditLogResponse toAuditResponse(AuditLog log) {
        Goal goal = log.getGoal();
        return new AuditLogResponse(
                log.getId(),
                goal.getId(),
                goal.getTitle(),
                goal.getEmployee().getFullName(),
                log.getChangedBy().getFullName(),
                log.getChangeType(),
                log.getFieldChanged(),
                log.getOldValue(),
                log.getNewValue(),
                log.getTimestamp(),
                log.getBlockchainTxHash());
    }
}
