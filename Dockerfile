# The WAR is built locally by scripts/push-docker.sh with `mvn clean package`.
# This Dockerfile only packages the already-built executable Spring Boot WAR.
ARG SOURCE_DATE_EPOCH=1577836800

FROM --platform=$BUILDPLATFORM eclipse-temurin:25-jdk AS exploder
ARG SOURCE_DATE_EPOCH
WORKDIR /exploded
COPY target/clipper-creator.war /tmp/app.war
RUN jar -xf /tmp/app.war && rm /tmp/app.war \
 && if [ -d WEB-INF/classes/static ]; then mv WEB-INF/classes/static /static; else mkdir -p /static; fi \
 && find . /static -exec touch -h -d "@${SOURCE_DATE_EPOCH}" {} +

FROM eclipse-temurin:25-jre

ARG APP_VERSION=unknown
ENV APP_VERSION=${APP_VERSION}

RUN apt-get update \
 && apt-get install -y --no-install-recommends ffmpeg python3 python3-pip ca-certificates \
 && python3 -m pip install --break-system-packages --no-cache-dir yt-dlp \
 && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY --from=exploder /exploded/WEB-INF/lib ./WEB-INF/lib
COPY --from=exploder /exploded/WEB-INF/lib-provided ./WEB-INF/lib-provided
COPY --from=exploder /static ./WEB-INF/classes/static
COPY --from=exploder /exploded/WEB-INF/classes ./WEB-INF/classes
COPY --from=exploder /exploded/META-INF ./META-INF
COPY --from=exploder /exploded/org ./org

EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.WarLauncher"]
