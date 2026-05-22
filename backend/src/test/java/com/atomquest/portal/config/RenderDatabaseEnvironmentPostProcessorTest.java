package com.atomquest.portal.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;

class RenderDatabaseEnvironmentPostProcessorTest {

    private final RenderDatabaseEnvironmentPostProcessor processor = new RenderDatabaseEnvironmentPostProcessor();

    @Test
    void convertsPostgresSchemeToJdbc() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("DATABASE_URL",
                        "postgres://atomquest:secret@dpg-abc123-a/atomquest_db?sslmode=require");

        processor.postProcessEnvironment(environment, new SpringApplication());

        assertThat(environment.getProperty("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://dpg-abc123-a:5432/atomquest_db?sslmode=require");
        assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("atomquest");
        assertThat(environment.getProperty("spring.datasource.password")).isEqualTo("secret");
    }

    @Test
    void leavesJdbcUrlUnchanged() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("DATABASE_URL", "jdbc:postgresql://localhost:5432/atomquest");

        processor.postProcessEnvironment(environment, new SpringApplication());

        assertThat(environment.getProperty("spring.datasource.url")).isNull();
    }

    @Test
    void prefersExplicitPostgresCredentials() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("DATABASE_URL", "postgres://ignored:ignored@host/db")
                .withProperty("POSTGRES_USER", "render-user")
                .withProperty("POSTGRES_PASSWORD", "render-pass");

        processor.postProcessEnvironment(environment, new SpringApplication());

        assertThat(environment.getProperty("spring.datasource.username")).isEqualTo("render-user");
        assertThat(environment.getProperty("spring.datasource.password")).isEqualTo("render-pass");
    }
}
