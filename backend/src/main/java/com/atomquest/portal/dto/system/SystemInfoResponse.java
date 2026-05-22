package com.atomquest.portal.dto.system;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SystemInfoResponse(
        @JsonProperty("app_name") String appName,
        String environment,
        @JsonProperty("ai_mode") String aiMode,
        @JsonProperty("blockchain_mode") String blockchainMode,
        @JsonProperty("sso_mode") String ssoMode,
        @JsonProperty("email_mode") String emailMode,
        @JsonProperty("teams_mode") String teamsMode
) {
}
