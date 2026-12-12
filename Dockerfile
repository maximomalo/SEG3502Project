FROM gradle:8.14.3-jdk21 AS build
WORKDIR /app
COPY build.gradle.kts settings.gradle.kts ./
COPY src ./src
RUN gradle --no-daemon bootJar

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
RUN groupadd --system cairn && useradd --system --gid cairn cairn
COPY --from=build --chown=cairn:cairn /app/build/libs/cairn.jar app.jar
USER cairn
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
