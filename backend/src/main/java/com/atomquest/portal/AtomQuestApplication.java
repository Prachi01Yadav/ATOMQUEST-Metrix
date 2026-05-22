package com.atomquest.portal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.atomquest.portal.config.AtomQuestProperties;

/**
 * AtomQuest 1.0 Goal Portal — Spring Boot entry point.
 * <p>
 * Replaces the FastAPI {@code app.main} factory. Component scan is limited to
 * {@code com.atomquest.portal} and its sub-packages per the migration blueprint.
 */
@SpringBootApplication
@EnableConfigurationProperties(AtomQuestProperties.class)
@EnableJpaAuditing
@EnableAsync
@EnableScheduling
public class AtomQuestApplication {

    public static void main(String[] args) {
        SpringApplication.run(AtomQuestApplication.class, args);
    }
}
