package com.atomquest.portal.dto.checkin;

import com.atomquest.portal.model.enums.CheckinGoalStatus;
import com.atomquest.portal.model.enums.Quarter;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CheckinCreateRequest(
        Quarter quarter,
        @JsonProperty("actual_value") Double actualValue,
        @JsonProperty("completion_date") LocalDate completionDate,
        @NotNull @JsonProperty("goal_status") CheckinGoalStatus goalStatus,
        @JsonProperty("employee_notes") String employeeNotes
) {
}
