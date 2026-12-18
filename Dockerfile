# syntax=docker/dockerfile:1

# ---- Compilación ----
FROM eclipse-temurin:25-jdk AS build
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
COPY src src
# La caché de ~/.m2 se reutiliza entre builds sin quedar dentro de la imagen
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q package -DskipTests \
    && java -Djarmode=tools -jar target/aluxe-*.jar extract --layers --launcher --destination /extracted

# ---- Ejecución ----
FROM eclipse-temurin:25-jre
RUN groupadd --system --gid 10001 aluxe && useradd --system --uid 10001 --gid aluxe --no-create-home aluxe
WORKDIR /app
# Capas de menos a más cambiantes: al tocar el código solo se reconstruye la última
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./
USER aluxe
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=3 \
    CMD curl -fsS http://localhost:8080/api/actuator/health/liveness >/dev/null || exit 1
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
