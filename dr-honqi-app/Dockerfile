# Test Environment Dockerfile for dr-driver-app
FROM eclipse-temurin:11-jre-alpine

WORKDIR /app

# Copy compiled jar
COPY target/dr-driver-app-*.jar app.jar

ENV JAVA_OPTS="-Xms256m -Xmx512m"

EXPOSE 5001

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
