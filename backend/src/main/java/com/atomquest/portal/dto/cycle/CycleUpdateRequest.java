package com.atomquest.portal.dto.cycle;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record CycleUpdateRequest(
        String name,
        @JsonProperty("goal_setting_open") LocalDate goalSettingOpen,
        @JsonProperty("q1_open") LocalDate q1Open,
        @JsonProperty("q2_open") LocalDate q2Open,
        @JsonProperty("q3_open") LocalDate q3Open,
        @JsonProperty("q4_open") LocalDate q4Open,
        @JsonProperty("is_active") Boolean active
) {
}
