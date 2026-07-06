# Test Environment Dockerfile for dr-driver-admin
FROM eclipse-temurin:11-jre-alpine

# 安装字体库（解决EasyExcel导出问题）
RUN apk add --no-cache fontconfig ttf-freefont

WORKDIR /app

# Copy compiled jar
COPY target/dr-driver-admin-*.jar app.jar

ENV JAVA_OPTS="-Xms256m -Xmx512m"

EXPOSE 5002

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
