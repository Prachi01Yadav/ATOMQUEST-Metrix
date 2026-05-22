package com.atomquest.portal.service;

import com.atomquest.portal.config.WebSocketSessionRegistry;
import com.atomquest.portal.model.Goal;
import com.atomquest.portal.model.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Mirrors FastAPI {@code event_service.py}. Uses {@link SimpMessagingTemplate} for STOMP subscribers
 * and mirrors payloads to raw {@code /ws} sessions for the React frontend.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WebSocketNotificationService {

    public static final String REDIS_CHANNEL_PREFIX = "ws:user:";

    private final SimpMessagingTemplate messagingTemplate;
    private final WebSocketSessionRegistry sessionRegistry;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public void notifyGoalSubmitted(Goal goal, User employee) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("type", "goal_submitted");
        payload.put("goal_id", goal.getId().toString());
        payload.put("employee_id", employee.getId().toString());
        payload.put("employee_name", employee.getFullName());
        payload.put("title", goal.getTitle());
        payload.put("cycle_id", goal.getCycle().getId().toString());

        if (employee.getManager() != null) {
            dispatch(employee.getManager().getId(), payload);
        }
        log.info("goal_submitted employee={} goal={}", employee.getId(), goal.getId());
    }

    public void notifyGoalApproved(Goal goal, User employee, User manager) {
        Map<String, Object> payload = Map.of(
                "type", "goal_approved",
                "goal_id", goal.getId().toString(),
                "title", goal.getTitle(),
                "manager_name", manager.getFullName(),
                "blockchain_tx_hash", goal.getBlockchainTxHash() != null ? goal.getBlockchainTxHash() : "");
        dispatch(employee.getId(), payload);
    }

    public void notifyGoalReturned(Goal goal, User employee, User manager, String comment) {
        Map<String, Object> payload = Map.of(
                "type", "goal_returned",
                "goal_id", goal.getId().toString(),
                "title", goal.getTitle(),
                "manager_name", manager.getFullName(),
                "comment", comment);
        dispatch(employee.getId(), payload);
    }

    public void notifyGoalsBulkApproved(User employee, User manager, int count, UUID cycleId) {
        Map<String, Object> payload = Map.of(
                "type", "goals_bulk_approved",
                "count", count,
                "manager_name", manager.getFullName(),
                "cycle_id", cycleId.toString());
        dispatch(employee.getId(), payload);
    }

    public void notifyCheckinLogged(Goal goal, User employee, String quarter) {
        if (employee.getManager() == null) {
            return;
        }
        Map<String, Object> payload = Map.of(
                "type", "checkin_logged",
                "goal_id", goal.getId().toString(),
                "employee_id", employee.getId().toString(),
                "employee_name", employee.getFullName(),
                "title", goal.getTitle(),
                "quarter", quarter);
        dispatch(employee.getManager().getId(), payload);
    }

    public void notifyEscalationTriggered(UUID adminId, String message, String ruleType) {
        Map<String, Object> payload = Map.of(
                "type", "escalation_triggered",
                "message", message,
                "rule_type", ruleType);
        dispatch(adminId, payload);
    }

    public void deliverLocally(UUID userId, String jsonPayload) {
        sessionRegistry.sendToUser(userId, jsonPayload);
    }

    private void dispatch(UUID userId, Map<String, Object> payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            messagingTemplate.convertAndSendToUser(userId.toString(), "/queue/notifications", payload);
            sessionRegistry.sendToUser(userId, json);
            redisTemplate.convertAndSend(REDIS_CHANNEL_PREFIX + userId, json);
        } catch (Exception ex) {
            log.error("Failed to dispatch WebSocket event to user {}", userId, ex);
        }
    }
}
