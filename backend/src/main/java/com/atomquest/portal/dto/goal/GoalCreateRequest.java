package com.atomquest.portal.dto.goal;

import com.atomquest.portal.model.enums.UoMType;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record GoalCreateRequest(
        @NotBlank @JsonProperty("thrust_area") String thrustArea,
        @NotBlank String title,
        String description,
        @NotNull @JsonProperty("uom_type") UoMType uomType,
        @JsonProperty("target_value") Double targetValue,
        @JsonProperty("target_date") LocalDate targetDate,
        @NotNull
        @DecimalMin(value = "10.0")
        @DecimalMax(value = "100.0")
        Double weightage,
        @NotNull @JsonProperty("cycle_id") UUID cycleId
) {
}
