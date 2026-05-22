package com.atomquest.portal.dto.ai;

import com.atomquest.portal.model.enums.UoMType;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record ScoreGoalRequest(
        @NotBlank String title,
        String description,
        @NotNull @JsonProperty("uom_type") UoMType uomType,
        @JsonProperty("target_value") Double targetValue,
        @JsonProperty("target_date") LocalDate targetDate
) {
}
