package com.atomquest.portal.dto.user;

import com.atomquest.portal.model.enums.Role;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UserCreateRequest(
        @NotBlank @Email String email,
        @NotBlank @JsonProperty("full_name") String fullName,
        @NotBlank String password,
        @NotNull Role role,
        String department,
        @JsonProperty("manager_id") UUID managerId
) {
}
