package com.atomquest.portal.dto.approval;

import com.atomquest.portal.dto.goal.GoalResponse;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record ApproveAllResponse(
        @JsonProperty("approved_count") int approvedCount,
        List<GoalResponse> goals
) {
}
