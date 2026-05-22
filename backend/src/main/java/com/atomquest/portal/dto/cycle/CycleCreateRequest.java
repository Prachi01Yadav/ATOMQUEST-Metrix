package com.atomquest.portal.dto.cycle;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CycleCreateRequest(
        @NotBlank String name,
        @NotNull @JsonProperty("goal_setting_open") LocalDate goalSettingOpen,
        @NotNull @JsonProperty("q1_open") LocalDate q1Open,
        @NotNull @JsonProperty("q2_open") LocalDate q2Open,
        @NotNull @JsonProperty("q3_open") LocalDate q3Open,
        @NotNull @JsonProperty("q4_open") LocalDate q4Open,
        @JsonProperty("is_active") Boolean active
) {
}
