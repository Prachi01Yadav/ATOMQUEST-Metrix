package com.atomquest.portal.dto.checkin;

import com.atomquest.portal.model.enums.Quarter;
import com.fasterxml.jackson.annotation.JsonProperty;

public record QuarterWindowStatusResponse(
        Quarter quarter,
        @JsonProperty("is_open") boolean open,
        String message,
        @JsonProperty("days_until_open") Integer daysUntilOpen
) {
}
