# Build Stage
FROM maven:3.9.6-eclipse-temurin-17-alpine AS builder
WORKDIR /workspace

# Cache dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy source code and build production jar
COPY src ./src
RUN mvn clean package -DskipTests

# Runtime Stage
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Create non-root group and user for container security
RUN addgroup -S medistock && adduser -S medistock -G medistock

# Create data directory for H2 persistent storage and grant permissions
RUN mkdir -p /app/data && chown -R medistock:medistock /app

# Switch to non-root user
USER medistock:medistock

# Copy compiled jar from builder stage
COPY --from=builder --chown=medistock:medistock /workspace/target/*.jar app.jar

# Expose standard Spring Boot HTTP port
EXPOSE 8080

# Configure persistent volume mount point
VOLUME /app/data

# Actuator Healthcheck for standalone Docker containers
HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# Launch Spring Boot with container-aware JVM settings
ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
