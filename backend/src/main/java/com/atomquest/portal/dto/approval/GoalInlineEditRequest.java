package com.atomquest.portal.dto.approval;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

import java.time.LocalDate;

public record GoalInlineEditRequest(
        @JsonProperty("target_value") Double targetValue,
        @JsonProperty("target_date") LocalDate targetDate,
        @DecimalMin(value = "10.0")
        @DecimalMax(value = "100.0")
        Double weightage
) {
}
