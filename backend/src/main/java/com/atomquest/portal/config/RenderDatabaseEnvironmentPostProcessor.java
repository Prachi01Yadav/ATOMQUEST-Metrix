package com.atomquest.portal.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Normalizes Render/Heroku-style {@code DATABASE_URL} values before Spring Boot
 * binds {@code spring.datasource.*}.
 * <p>
 * Render Postgres URLs use {@code postgres://user:pass@host:5432/db}, but JDBC
 * requires {@code jdbc:postgresql://host:5432/db} with optional separate credentials.
 */
public class RenderDatabaseEnvironmentPostProcessor implements EnvironmentPostProcessor {

    private static final String DATABASE_URL = "DATABASE_URL";
    private static final String PROPERTY_SOURCE = "renderDatabaseUrl";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        String databaseUrl = environment.getProperty(DATABASE_URL);
        if (databaseUrl == null || databaseUrl.isBlank()) {
            return;
        }

        String trimmed = databaseUrl.trim();
        if (trimmed.startsWith("jdbc:")) {
            return;
        }

        if (!trimmed.startsWith("postgres://") && !trimmed.startsWith("postgresql://")) {
            return;
        }

        try {
            Map<String, Object> properties = new HashMap<>();
            ParsedPostgresUrl parsed = parsePostgresUrl(trimmed);

            properties.put("spring.datasource.url", parsed.jdbcUrl());

            String username = environment.getProperty("POSTGRES_USER");
            String password = environment.getProperty("POSTGRES_PASSWORD");

            if (username == null || username.isBlank()) {
                username = parsed.username();
            }
            if (password == null) {
                password = parsed.password();
            }

            if (username != null && !username.isBlank()) {
                properties.put("spring.datasource.username", username);
            }
            if (password != null) {
                properties.put("spring.datasource.password", password);
            }

            environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE, properties));
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Invalid DATABASE_URL for PostgreSQL: " + trimmed, ex);
        }
    }

    private static ParsedPostgresUrl parsePostgresUrl(String databaseUrl) {
        String normalized = databaseUrl.startsWith("postgres://")
                ? "postgresql://" + databaseUrl.substring("postgres://".length())
                : databaseUrl;

        URI uri = URI.create(normalized);
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("missing host");
        }

        String username = null;
        String password = null;
        if (uri.getUserInfo() != null && !uri.getUserInfo().isBlank()) {
            String[] credentials = uri.getUserInfo().split(":", 2);
            username = decode(credentials[0]);
            password = credentials.length > 1 ? decode(credentials[1]) : "";
        }

        String path = uri.getPath() == null || uri.getPath().isBlank() ? "" : uri.getPath();
        String query = uri.getQuery() == null || uri.getQuery().isBlank() ? "" : "?" + uri.getQuery();

        int port = uri.getPort() > 0 ? uri.getPort() : 5432;
        String jdbcUrl = "jdbc:postgresql://" + uri.getHost() + ":" + port + path + query;

        return new ParsedPostgresUrl(jdbcUrl, username, password);
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private record ParsedPostgresUrl(String jdbcUrl, String username, String password) {
    }
}
