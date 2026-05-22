package com.atomquest.portal.dto.admin;

import com.atomquest.portal.dto.goal.GoalResponse;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record UnlockGoalResponse(
        GoalResponse goal,
        @JsonProperty("audit_log_id") UUID auditLogId,
        @JsonProperty("blockchain_tx_hash") String blockchainTxHash
) {
}
