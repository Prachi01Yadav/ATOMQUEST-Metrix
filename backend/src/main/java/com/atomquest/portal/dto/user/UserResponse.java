package com.atomquest.portal.dto.user;

import com.atomquest.portal.model.enums.Role;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        @JsonProperty("full_name") String fullName,
        Role role,
        @JsonProperty("manager_id") UUID managerId,
        String department,
        @JsonProperty("created_at") Instant createdAt
) {
}
