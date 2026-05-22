package com.atomquest.portal.dto.escalation;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record EscalationLogResponse(
        UUID id,
        @JsonProperty("rule_id") UUID ruleId,
        @JsonProperty("target_user_id") UUID targetUserId,
        @JsonProperty("target_user_name") String targetUserName,
        String message,
        @JsonProperty("sent_at") Instant sentAt,
        @JsonProperty("resolved_at") Instant resolvedAt
) {
}
