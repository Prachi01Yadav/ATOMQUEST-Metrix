package com.atomquest.portal.dto.ai;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RiskAnalysisRequest(
        @NotNull @JsonProperty("employee_id") UUID employeeId,
        @NotNull @JsonProperty("cycle_id") UUID cycleId
) {
}
