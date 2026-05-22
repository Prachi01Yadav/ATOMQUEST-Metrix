package com.atomquest.portal.dto.checkin;

import com.atomquest.portal.model.enums.CheckinGoalStatus;
import com.atomquest.portal.model.enums.Quarter;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record CheckinResponse(
        UUID id,
        @JsonProperty("goal_id") UUID goalId,
        Quarter quarter,
        @JsonProperty("actual_value") Double actualValue,
        @JsonProperty("completion_date") LocalDate completionDate,
        @JsonProperty("goal_status") CheckinGoalStatus goalStatus,
        @JsonProperty("employee_notes") String employeeNotes,
        @JsonProperty("manager_comment") String managerComment,
        @JsonProperty("computed_score") Double computedScore,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt
) {
}
