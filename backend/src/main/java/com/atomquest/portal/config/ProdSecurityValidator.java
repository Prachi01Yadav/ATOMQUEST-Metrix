package com.atomquest.portal.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Ensures production deployments set a strong JWT signing key via Render env vars.
 */
@Component
@Profile("prod")
@RequiredArgsConstructor
public class ProdSecurityValidator {

    private static final int MIN_SECRET_LENGTH = 32;

    private final AtomQuestProperties properties;

    @PostConstruct
    void validateJwtSecret() {
        String secret = properties.getJwt().getSecret();
        if (secret == null || secret.isBlank() || secret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalStateException(
                    "JWT_SECRET must be set in production (minimum " + MIN_SECRET_LENGTH + " characters). "
                            + "Add it in the Render dashboard under Environment.");
        }
    }
}
