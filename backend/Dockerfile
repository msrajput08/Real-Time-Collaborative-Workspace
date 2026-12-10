FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
# Optional CI-only Maven cache is populated by the runner from Maven Central.
# Both paths compile and package the source; the cache avoids duplicate downloads.
COPY . .
RUN if [ -d .ci-m2 ]; then mkdir -p /root/.m2 && mv .ci-m2 /root/.m2/repository && mvn -s .ci-maven-settings.xml -B -o -DskipTests package; else mvn -B -DskipTests package; fi
FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* && groupadd -r app && useradd -r -g app app
WORKDIR /app
RUN mkdir /app/storage && chown app:app /app/storage
COPY --from=build /app/target/workspace-1.0.0.jar /app/app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
