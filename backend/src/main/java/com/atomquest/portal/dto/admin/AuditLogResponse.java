package com.atomquest.portal.dto.admin;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        @JsonProperty("goal_id") UUID goalId,
        @JsonProperty("goal_title") String goalTitle,
        @JsonProperty("employee_name") String employeeName,
        @JsonProperty("changed_by_name") String changedByName,
        @JsonProperty("change_type") String changeType,
        @JsonProperty("field_changed") String fieldChanged,
        @JsonProperty("old_value") String oldValue,
        @JsonProperty("new_value") String newValue,
        Instant timestamp,
        @JsonProperty("blockchain_tx_hash") String blockchainTxHash
) {
}
