package com.atomquest.portal.dto.goal;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record GoalValidationResponse(
        boolean valid,
        @JsonProperty("total_weightage") double totalWeightage,
        List<ValidationErrorDetail> errors
) {
}
