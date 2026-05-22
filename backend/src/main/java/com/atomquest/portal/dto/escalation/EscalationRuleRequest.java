package com.atomquest.portal.dto.escalation;

import com.atomquest.portal.model.enums.EscalationRuleType;
import com.atomquest.portal.model.enums.NotificationTarget;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record EscalationRuleRequest(
        @NotNull @JsonProperty("rule_type") EscalationRuleType ruleType,
        @NotNull @JsonProperty("threshold_days") Integer thresholdDays,
        @NotNull @JsonProperty("notification_target") NotificationTarget notificationTarget,
        @JsonProperty("is_active") Boolean active
) {
}
