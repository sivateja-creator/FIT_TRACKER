# =====================================================================
# FitTrack Backend - Production Multi-Stage Dockerfile
# Optimized for free-tier containers (512 MB RAM: Render / Koyeb / Railway)
# =====================================================================

# ---- Stage 1: Build with Maven + JDK 21 ----
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

# Cache dependencies first
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Build executable JAR
COPY src ./src
RUN mvn -B clean package -DskipTests

# ---- Stage 2: Lightweight JRE 21 Runtime ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Run as non-root user for security
RUN addgroup -S fittrack && adduser -S fittrack -G fittrack
COPY --from=build --chown=fittrack:fittrack /app/target/*.jar app.jar
USER fittrack

# Memory limits tuned for 512 MB RAM free tiers
ENV JAVA_TOOL_OPTIONS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=65.0 -Xmx340m -Xss512k -Djava.security.egd=file:/dev/./urandom"
ENV PORT=8080

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
