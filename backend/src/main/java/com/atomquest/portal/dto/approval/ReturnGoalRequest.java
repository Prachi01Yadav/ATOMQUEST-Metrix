package com.atomquest.portal.dto.approval;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReturnGoalRequest(
        @NotBlank @Size(min = 1) String comment
) {
}
