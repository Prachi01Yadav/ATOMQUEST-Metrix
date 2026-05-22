package com.atomquest.portal.dto.approval;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record TeamMemberSummary(
        @JsonProperty("employee_id") UUID employeeId,
        @JsonProperty("full_name") String fullName,
        String department,
        @JsonProperty("total_goals") int totalGoals,
        @JsonProperty("submitted_count") int submittedCount,
        @JsonProperty("locked_count") int lockedCount,
        @JsonProperty("draft_count") int draftCount,
        @JsonProperty("returned_count") int returnedCount,
        @JsonProperty("pending_approval") int pendingApproval
) {
}
