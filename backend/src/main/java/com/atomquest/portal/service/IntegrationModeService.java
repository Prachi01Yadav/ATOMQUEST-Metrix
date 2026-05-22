package com.atomquest.portal.service;

import com.atomquest.portal.config.AtomQuestProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class IntegrationModeService {

    private final AtomQuestProperties properties;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    public String aiMode() {
        AtomQuestProperties.Integrations.Ai ai = properties.getIntegrations().getAi();
        return resolveMode(ai.getMode(), hasText(ai.getAnthropicApiKey()));
    }

    public boolean isAiLive() {
        return "live".equals(aiMode());
    }

    public String blockchainMode() {
        return properties.getIntegrations().getBlockchain().getMode();
    }

    public boolean isBlockchainLive() {
        return "live".equalsIgnoreCase(blockchainMode());
    }

    public String ssoMode() {
        return properties.getIntegrations().getSso().getMode();
    }

    public String emailMode() {
        boolean credentialsPresent = hasText(mailUsername) && hasText(mailPassword);
        return resolveMode(properties.getIntegrations().getEmail().getMode(), credentialsPresent);
    }

    public String teamsMode() {
        AtomQuestProperties.Integrations.Teams teams = properties.getIntegrations().getTeams();
        return resolveMode(teams.getMode(), hasText(teams.getWebhookUrl()));
    }

    private String resolveMode(String configuredMode, boolean liveCredentialsPresent) {
        if ("mock".equalsIgnoreCase(configuredMode)) {
            return "mock";
        }
        if ("live".equalsIgnoreCase(configuredMode)) {
            return "live";
        }
        return liveCredentialsPresent ? "live" : "mock";
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
