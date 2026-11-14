# syntax=docker/dockerfile:1
# Tactical Arena API (Spring Boot, Java 17). Build context: this backend/ directory.
#   docker build -t tactical-arena-api backend
#   docker run --rm -p 8080:8080 -e ROOMS_LAN_ADDRESSES=false tactical-arena-api
# Tests are not run here; run `./gradlew build` before pushing (see docs/DEPLOYMENT.md).

FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
# Build scripts first, so dependency downloads stay cached until a build file changes.
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle gradle
COPY engine/build.gradle.kts engine/
COPY api/build.gradle.kts api/
COPY lab/build.gradle.kts lab/
RUN ./gradlew --no-daemon --quiet :api:dependencies > /dev/null
COPY engine/src engine/src
COPY api/src api/src
RUN ./gradlew --no-daemon :api:bootJar -x test \
 && find api/build/libs -name '*.jar' ! -name '*-plain.jar' -exec cp {} /app.jar \;

# Multi-architecture JRE (Ubuntu): the same image runs on the host's amd64 and on arm64 laptops for local tests.
FROM eclipse-temurin:17-jre
RUN groupadd --system app && useradd --system --gid app --no-create-home app
WORKDIR /app
COPY --from=build /app.jar app.jar
USER app
# Sized for a 512 MB instance: heap at 60% of the container limit leaves room for metaspace, code cache and threads.
# The serial collector suits one small CPU share. On OutOfMemoryError the process exits so the host restarts it
# rather than limping on. Override any of it with JAVA_OPTS.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=60 -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError -Xss512k -XX:MaxMetaspaceSize=128m -XX:ReservedCodeCacheSize=48m"
# The server listens on $PORT when the host sets it (Render: 10000), otherwise 8080.
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
