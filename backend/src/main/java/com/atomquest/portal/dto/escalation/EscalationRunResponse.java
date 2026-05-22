package com.atomquest.portal.dto.escalation;

import com.fasterxml.jackson.annotation.JsonProperty;

public record EscalationRunResponse(
        @JsonProperty("rules_evaluated") int rulesEvaluated,
        @JsonProperty("escalations_created") int escalationsCreated
) {
}
