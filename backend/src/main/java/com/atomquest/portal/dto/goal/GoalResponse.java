package com.atomquest.portal.dto.goal;

import com.atomquest.portal.model.enums.GoalStatus;
import com.atomquest.portal.model.enums.UoMType;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record GoalResponse(
        UUID id,
        @JsonProperty("employee_id") UUID employeeId,
        @JsonProperty("cycle_id") UUID cycleId,
        @JsonProperty("thrust_area") String thrustArea,
        String title,
        String description,
        @JsonProperty("uom_type") UoMType uomType,
        @JsonProperty("target_value") Double targetValue,
        @JsonProperty("target_date") LocalDate targetDate,
        Double weightage,
        GoalStatus status,
        @JsonProperty("is_shared") boolean shared,
        @JsonProperty("shared_by") UUID sharedBy,
        @JsonProperty("primary_shared_goal_id") UUID primarySharedGoalId,
        @JsonProperty("blockchain_tx_hash") String blockchainTxHash,
        @JsonProperty("blockchain_verified") boolean blockchainVerified,
        @JsonProperty("manager_return_comment") String managerReturnComment,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt,
        @JsonProperty("locked_at") Instant lockedAt
) {
}
