package com.atomquest.portal.dto.goal;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GoalSubmitResponse(
        @JsonProperty("submitted_count") int submittedCount,
        String message
) {
}
