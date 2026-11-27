# ==============================================================================
# Production Runtime with Eclipse Temurin JRE 17 (Alpine)
# ==============================================================================
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Create non-root group and user for container security hardening
RUN addgroup -S medistock && adduser -S medistock -G medistock

# Create directory for file-based H2 database persistence and assign ownership
RUN mkdir -p /app/data && chown -R medistock:medistock /app

# Switch to non-root user
USER medistock:medistock

# Copy compiled Spring Boot executable JAR directly from host target/ directory
COPY --chown=medistock:medistock target/*.jar app.jar

# Configure default server port (8081 matches local MediStock configuration)
ENV SERVER_PORT=8081

# Expose application port
EXPOSE 8081

# Configure persistent volume mount point for H2 database
VOLUME /app/data

# Container Health Check via Spring Boot Actuator
HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:${SERVER_PORT}/actuator/health || exit 1

# Launch Spring Boot with container-optimized JVM memory limits
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", \
  "app.jar"]
