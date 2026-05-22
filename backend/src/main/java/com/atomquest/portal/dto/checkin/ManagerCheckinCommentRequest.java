package com.atomquest.portal.dto.checkin;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record ManagerCheckinCommentRequest(
        @NotBlank @JsonProperty("manager_comment") String managerComment
) {
}
