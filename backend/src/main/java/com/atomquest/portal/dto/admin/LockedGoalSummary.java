package com.atomquest.portal.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record LockedGoalSummary(
        @JsonProperty("goal_id") UUID goalId,
        String title,
        @JsonProperty("employee_name") String employeeName,
        String department,
        Double weightage,
        @JsonProperty("locked_at") Instant lockedAt
) {
}
