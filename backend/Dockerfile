# =============================================================================
# AITRICS Vital Monitoring System - Dockerfile
# Multi-stage build for optimized production image
# =============================================================================

# -----------------------------------------------------------------------------
# Build Stage: Compile and package the application
# Using Gradle 8.5 with JDK 21 for building
# -----------------------------------------------------------------------------
FROM gradle:8.5-jdk21 AS builder

WORKDIR /app

# Copy Gradle configuration files first for dependency caching
COPY settings.gradle.kts gradle.properties ./
COPY gradle ./gradle
COPY app/build.gradle.kts ./app/

# Download dependencies (this layer is cached for faster subsequent builds)
RUN gradle dependencies --no-daemon || true

# Copy source code and build the application
COPY . .
RUN gradle :app:build -x test --no-daemon

# -----------------------------------------------------------------------------
# Runtime Stage: Minimal production image
# Using Alpine-based JRE for smallest footprint
# -----------------------------------------------------------------------------
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Security: Create non-root user and group
RUN addgroup -g 1001 -S appgroup && \
    adduser -u 1001 -S appuser -G appgroup

# Copy the built JAR from builder stage
COPY --from=builder /app/app/build/libs/*.jar app.jar

# Set proper ownership for the application directory
RUN chown -R appuser:appgroup /app

# Switch to non-root user for runtime
USER appuser

# Health check for container orchestration
HEALTHCHECK --interval=30s --timeout=3s --start-period=10s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# Expose the application port
EXPOSE 8080

# JVM options can be customized via JAVA_OPTS environment variable
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
