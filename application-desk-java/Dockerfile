# Multi-stage build. Run from the REPOSITORY ROOT (the build reads the shared prompts in ApplicationDesk/):
#   docker build -f application-desk-java/Dockerfile -t application-desk .
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY ApplicationDesk/prompts ApplicationDesk/prompts
COPY ApplicationDesk/specs/schemas ApplicationDesk/specs/schemas
COPY ApplicationDesk/tests/unit/golden ApplicationDesk/tests/unit/golden
# The built browser app (served at /); CI checks it matches its sources before this image is built.
COPY ApplicationDesk/index.html ApplicationDesk/index.html
# Unicode PDF fonts (Liberation Sans, SIL OFL 1.1) for exports with Polish, Greek, Cyrillic, ... text
COPY ApplicationDesk/fonts ApplicationDesk/fonts
COPY application-desk-java/pom.xml application-desk-java/pom.xml
RUN mvn -B -q -f application-desk-java/pom.xml dependency:go-offline
COPY application-desk-java/src application-desk-java/src
RUN mvn -B -q -f application-desk-java/pom.xml package -DskipTests \
 && java -Djarmode=tools -jar application-desk-java/target/application-desk-service-*.jar extract --layers --launcher --destination /extracted

FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
# Layered copy: dependencies change rarely, so image updates stay small.
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./
USER app
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
HEALTHCHECK --interval=30s --timeout=3s --start-period=40s CMD wget -qO- http://localhost:8080/actuator/health/liveness || exit 1
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
