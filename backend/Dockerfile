FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
# Resolve dependencies in the same Maven environment that compiles the image.
# A BuildKit cache is an optimization, never an offline build requirement.
COPY pom.xml .
COPY .mvn/ci-settings.xml .mvn/ci-settings.xml
COPY src src
RUN --mount=type=cache,target=/root/.m2/repository,sharing=locked mvn -s .mvn/ci-settings.xml -B -DskipTests package
FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* && groupadd -r app && useradd -r -g app app
WORKDIR /app
RUN mkdir /app/storage && chown app:app /app/storage
COPY --from=build /app/target/workspace-1.0.0.jar /app/app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
