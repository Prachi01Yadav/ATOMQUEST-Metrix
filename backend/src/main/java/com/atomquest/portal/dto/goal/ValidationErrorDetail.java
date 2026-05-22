package com.atomquest.portal.dto.goal;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ValidationErrorDetail(
        String field,
        String message
) {
}
