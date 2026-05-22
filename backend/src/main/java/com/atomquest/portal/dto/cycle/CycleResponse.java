package com.atomquest.portal.dto.cycle;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record CycleResponse(
        UUID id,
        String name,
        @JsonProperty("goal_setting_open") LocalDate goalSettingOpen,
        @JsonProperty("q1_open") LocalDate q1Open,
        @JsonProperty("q2_open") LocalDate q2Open,
        @JsonProperty("q3_open") LocalDate q3Open,
        @JsonProperty("q4_open") LocalDate q4Open,
        @JsonProperty("is_active") boolean active,
        @JsonProperty("created_at") Instant createdAt
) {
}
