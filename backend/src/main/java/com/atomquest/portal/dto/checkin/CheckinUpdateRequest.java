package com.atomquest.portal.dto.checkin;

import com.atomquest.portal.model.enums.CheckinGoalStatus;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record CheckinUpdateRequest(
        @JsonProperty("actual_value") Double actualValue,
        @JsonProperty("completion_date") LocalDate completionDate,
        @JsonProperty("goal_status") CheckinGoalStatus goalStatus,
        @JsonProperty("employee_notes") String employeeNotes
) {
}
