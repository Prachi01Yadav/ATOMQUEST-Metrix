package com.atomquest.portal.dto.escalation;

import com.atomquest.portal.model.enums.EscalationRuleType;
import com.atomquest.portal.model.enums.NotificationTarget;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record EscalationRuleResponse(
        UUID id,
        @JsonProperty("rule_type") EscalationRuleType ruleType,
        @JsonProperty("threshold_days") int thresholdDays,
        @JsonProperty("notification_target") NotificationTarget notificationTarget,
        @JsonProperty("is_active") boolean active
) {
}
