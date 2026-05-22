# =============================================================================
# AtomQuest Portal — multi-stage production image (Spring Boot 3.x / Java 17)
# =============================================================================
# Build context: backend/   (see docker-compose: context ./backend)
# Render: set DATABASE_URL (JDBC), REDIS_URL, JWT_SECRET, SPRING_PROFILES_ACTIVE=prod
# =============================================================================

# -----------------------------------------------------------------------------
# Stage 1: BUILD
# Official Maven 3.9 + Eclipse Temurin JDK 17 — compile and package the app.
# -----------------------------------------------------------------------------
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

# --- Dependency layer (cached until pom.xml changes) -------------------------
# Copy only the POM first so Docker reuses this layer on every source edit.
# Without this split, any src/ change would invalidate the layer and force Maven
# to re-download the entire dependency tree on each build.
COPY pom.xml .

# Pull all dependencies and build plugins into the local Maven repository.
# dependency:go-offline resolves everything needed for an offline build later.
# -B  = batch mode (CI-friendly, no ANSI prompts)
# -ntp = no transfer progress (cleaner CI logs)
RUN mvn -B -ntp dependency:go-offline

# --- Application layer (invalidated when src/ or pom.xml changes) ------------
COPY src ./src

# Package the executable Spring Boot fat JAR (tests skipped for faster CI/CD).
RUN mvn -B -ntp clean package -DskipTests

# -----------------------------------------------------------------------------
# Stage 2: RUNTIME
# Lightweight JRE-only image — no JDK, no Maven, minimal attack surface.
# -----------------------------------------------------------------------------
FROM eclipse-temurin:17-jre-jammy AS runtime

# Standard UTC default — consistent logs, scheduled jobs, and DB timestamps.
ENV TZ=UTC
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime \
    && echo $TZ > /etc/timezone

# JVM tuning for Render free tier (~512 MiB RAM):
#   UseG1GC            — low-pause collector suited to small heaps
#   MaxRAMPercentage   — cap heap relative to cgroup memory limit (Java 17 default container awareness)
#   UseStringDeduplication — reduce heap pressure from duplicated strings
#   java.security.egd  — non-blocking entropy for faster startup on constrained hosts
ENV JAVA_OPTS="-XX:+UseG1GC \
-XX:MaxRAMPercentage=75.0 \
-XX:+UseStringDeduplication \
-Djava.security.egd=file:/dev/./urandom"

# Spring Boot server port (matches frontend WebSocket default and docker-compose).
# On Render, set SERVER_PORT to the platform-assigned PORT if they differ.
ENV SERVER_PORT=8000
ENV SPRING_PROFILES_ACTIVE=prod

WORKDIR /app

# Non-root runtime user (container security best practice).
RUN groupadd -r atomquest && useradd -r -g atomquest atomquest

# Copy the repackaged executable JAR from the build stage.
# Wildcard avoids hard-coding the SNAPSHOT version string in this file.
COPY --from=build --chown=atomquest:atomquest \
    /app/target/atomquest-portal-*.jar \
    app.jar

USER atomquest

EXPOSE 8000

# shell form expands $JAVA_OPTS at runtime so flags remain overridable via env.
ENTRYPOINT exec java $JAVA_OPTS -jar /app/app.jar
