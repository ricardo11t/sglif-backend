# syntax=docker/dockerfile:1

FROM eclipse-temurin:25-jdk AS deps
WORKDIR /workspace

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

FROM deps AS dev
EXPOSE 8080
CMD ["./mvnw", "spring-boot:run", "-Dspring-boot.run.profiles=dev"]

FROM deps AS builder
COPY src ./src
RUN ./mvnw package -DskipTests -B \
    && JAR_FILE=$(find target -maxdepth 1 -name '*.jar' ! -name '*-plain.jar' | head -n 1) \
    && cp "$JAR_FILE" /tmp/app.jar \
    && java -Djarmode=tools -jar /tmp/app.jar extract --destination /workspace/extracted

FROM eclipse-temurin:25-jre-alpine AS prod
WORKDIR /app

RUN addgroup -g 10001 -S sglif \
    && adduser -u 10001 -S -G sglif sglif

COPY --from=builder --chown=sglif:sglif /workspace/extracted/lib/ ./lib/
COPY --from=builder --chown=sglif:sglif /workspace/extracted/*.jar ./app.jar

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -Djava.security.egd=file:/dev/urandom"

USER sglif
EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=5s --start-period=30s --retries=5 \
    CMD wget -qO- http://127.0.0.1:8080/actuator/health/readiness | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
