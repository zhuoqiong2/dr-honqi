# Production Dockerfile for dr-driver-app
# Build: docker build -f Dockerfile.app -t dr-driver-app:latest .

FROM eclipse-temurin:11-jre-alpine-jre

# Labels
LABEL maintainer="DragonRise Driver Team"
LABEL version="1.0"
LABEL description="Driver Centre App Service"

# Set working directory
WORKDIR /app

# Create non-root user for security
RUN addgroup -g 1000 -S appgroup && \
    adduser -u 1000 -S appuser -G appgroup

# Copy jar file
COPY dr-driver-app/target/dr-driver-app-*.jar app.jar

# Create log directory
RUN mkdir -p /var/log/app && \
    chown -R appuser:appgroup /var/log/app && \
    chown -R appuser:appgroup /app

# Switch to non-root user
USER appuser

# Expose port
EXPOSE 5001

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider http://localhost:5001/actuator/health || exit 1

# JVM optimization for containers
ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -XX:+UnlockExperimentalVMOptions -XX:+UseCGroupMemoryLimitForHeap -XX:InitiatingHeapOccupancyPercent=45 -XX:+ParallelRefProcEnabled -XX:MaxTenuringThreshold=6 -XX:+DisableExplicitGC -XX:+AlwaysPreTouch -Djava.security.egd=file:/dev/./urandom -Dsun.net.inetaddr.ttl=60"

# Run application
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
