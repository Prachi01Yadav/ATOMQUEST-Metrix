package com.atomquest.portal.dto.ai;

import jakarta.validation.constraints.NotBlank;

public record ParseNlRequest(
        @NotBlank String text
) {
}
