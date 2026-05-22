package com.atomquest.portal.dto.auth;

import com.atomquest.portal.model.enums.Role;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {

    private UUID id;
    private String email;

    @JsonProperty("full_name")
    private String fullName;

    private Role role;

    @JsonProperty("manager_id")
    private UUID managerId;

    private String department;

    @JsonProperty("created_at")
    private Instant createdAt;
}
