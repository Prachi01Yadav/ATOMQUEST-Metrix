package com.atomquest.portal.service;

import com.atomquest.portal.model.AuditLog;
import com.atomquest.portal.model.Goal;
import com.atomquest.portal.model.User;
import com.atomquest.portal.repository.AuditLogRepository;
import com.atomquest.portal.repository.GoalRepository;
import com.atomquest.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final GoalRepository goalRepository;
    private final UserRepository userRepository;
    private final BlockchainService blockchainService;

    @Transactional
    public AuditLog recordChange(
            UUID goalId,
            UUID changedBy,
            String changeType,
            String fieldChanged,
            String oldValue,
            String newValue,
            boolean publishToChain
    ) {
        Goal goal = goalRepository.findById(goalId)
                .orElseThrow(() -> new IllegalStateException("Goal not found for audit: " + goalId));
        User user = userRepository.findById(changedBy)
                .orElseThrow(() -> new IllegalStateException("User not found for audit: " + changedBy));

        AuditLog audit = AuditLog.builder()
                .goal(goal)
                .changedBy(user)
                .changeType(changeType)
                .fieldChanged(fieldChanged)
                .oldValue(oldValue)
                .newValue(newValue)
                .timestamp(Instant.now())
                .build();
        auditLogRepository.save(audit);

        if (publishToChain) {
            try {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("goal_id", goalId.toString());
                payload.put("change_type", changeType);
                payload.put("field_changed", fieldChanged);
                payload.put("old_value", oldValue);
                payload.put("new_value", newValue);
                payload.put("by", changedBy.toString());
                payload.put("timestamp", Instant.now().toString());

                String dataHash = blockchainService.hashAuditPayload(payload);
                String txHash = blockchainService.publishHash(goalId, dataHash);
                audit.setBlockchainTxHash(txHash);
                auditLogRepository.save(audit);
            } catch (Exception ex) {
                log.error("Audit blockchain publish failed for goal {}", goalId, ex);
            }
        }

        return audit;
    }
}
