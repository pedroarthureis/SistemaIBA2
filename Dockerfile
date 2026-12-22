FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw --batch-mode dependency:go-offline
COPY src src
RUN ./mvnw --batch-mode verify

FROM eclipse-temurin:17-jre-alpine
RUN apk add --no-cache curl && addgroup -S iba && adduser -S -G iba iba
WORKDIR /app
COPY --from=build /app/target/SistemaIBA-*.jar /app/iba.jar
USER iba
EXPOSE 8181
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD curl -fsS "http://127.0.0.1:${PORT:-8181}/healthz" | grep -qx ok || exit 1
ENTRYPOINT ["java", "-jar", "/app/iba.jar"]
