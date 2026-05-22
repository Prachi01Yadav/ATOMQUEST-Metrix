package com.atomquest.portal.dto.goal;

import com.atomquest.portal.model.enums.UoMType;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

import java.time.LocalDate;

public record GoalUpdateRequest(
        @JsonProperty("thrust_area") String thrustArea,
        String title,
        String description,
        @JsonProperty("uom_type") UoMType uomType,
        @JsonProperty("target_value") Double targetValue,
        @JsonProperty("target_date") LocalDate targetDate,
        @DecimalMin(value = "10.0")
        @DecimalMax(value = "100.0")
        Double weightage
) {
}
