package com.atomquest.portal.dto.user;

import com.atomquest.portal.model.enums.Role;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

public record UserUpdateRequest(
        @JsonProperty("full_name") String fullName,
        Role role,
        String department,
        @JsonProperty("manager_id") UUID managerId
) {
}
