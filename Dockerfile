# Backend CAR-HMS (Kotlin / Spring Boot) — construction en deux étapes.
FROM gradle:8.10.2-jdk21 AS build
WORKDIR /workspace
# Dépendances d'abord (couche mise en cache tant que les fichiers Gradle ne changent pas).
COPY settings.gradle.kts build.gradle.kts ./
RUN gradle dependencies --no-daemon -q > /dev/null 2>&1 || true
COPY src src
RUN gradle bootJar --no-daemon -x test

FROM eclipse-temurin:21-jre
WORKDIR /app
ENV TZ=America/Toronto
RUN useradd --system --uid 1001 carhms
COPY --from=build /workspace/build/libs/*.jar /app/car-hms.jar
USER carhms
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/car-hms.jar"]
