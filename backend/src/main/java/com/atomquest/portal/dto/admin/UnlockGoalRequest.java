package com.atomquest.portal.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UnlockGoalRequest(
        @NotBlank @Size(min = 5) String reason
) {
}
