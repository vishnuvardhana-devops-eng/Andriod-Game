# syntax=docker/dockerfile:1.7
#
# Ludo Masti – Docker build
#
#   Stage 1  "builder"  : JDK 17 + Android SDK, runs unit tests and builds the minified release APK.
#   Stage 2  "apk"      : scratch image holding only the APK (use with `docker build --output`).
#   Stage 3  (default)  : tiny BusyBox web server (~5 MB) that serves a download page for the APK.
#
# Build & run locally:
#   docker build -t ludo-masti .
#   docker run --rm -p 8080:8080 ludo-masti        # open http://localhost:8080 on your phone
#
# Just extract the APK:
#   docker build --target apk --output type=local,dest=out .

############################ 1. builder ############################
FROM eclipse-temurin:17-jdk-jammy AS builder

ARG CMDLINE_TOOLS_VERSION=11076708
ENV ANDROID_HOME=/opt/android-sdk \
    GRADLE_OPTS="-Dorg.gradle.daemon=false -Dorg.gradle.jvmargs=-Xmx3g"
ENV PATH="${PATH}:${ANDROID_HOME}/cmdline-tools/latest/bin"

RUN apt-get update \
 && apt-get install -y --no-install-recommends curl unzip \
 && rm -rf /var/lib/apt/lists/*

RUN mkdir -p ${ANDROID_HOME}/cmdline-tools \
 && curl -fsSL -o /tmp/tools.zip https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS_VERSION}_latest.zip \
 && unzip -q /tmp/tools.zip -d ${ANDROID_HOME}/cmdline-tools \
 && mv ${ANDROID_HOME}/cmdline-tools/cmdline-tools ${ANDROID_HOME}/cmdline-tools/latest \
 && rm /tmp/tools.zip \
 && yes | sdkmanager --licenses > /dev/null \
 && sdkmanager "platforms;android-35" "build-tools;35.0.0" "build-tools;34.0.0" "platform-tools" > /dev/null

WORKDIR /src

# Gradle wrapper + build scripts first so dependency downloads are cached between code changes.
COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle ./gradle
RUN chmod +x gradlew && ./gradlew --version

COPY app ./app
# Optional build secrets (BuildKit). Without them the APK builds with online play switched off and the debug key.
#   google_services   : contents of google-services.json
#   keystore          : base64 of the release keystore
#   keystore_password : its password (alias "ludo")
# BuildKit leaves secret mounts out of the cache key, so the workflow passes a hash of the secrets here.
# Changing a secret then rebuilds the APK, instead of reusing a cached one built with the old (or no) secrets.
ARG SECRETS_FINGERPRINT=none
RUN --mount=type=cache,target=/root/.gradle/caches \
    --mount=type=secret,id=google_services,required=false \
    --mount=type=secret,id=keystore,required=false \
    --mount=type=secret,id=keystore_password,required=false \
    set -e; \
    echo "Secrets fingerprint: ${SECRETS_FINGERPRINT}"; \
    if [ -s /run/secrets/google_services ]; then cp /run/secrets/google_services app/google-services.json; echo "Firebase config: yes"; else echo "Firebase config: no (online play disabled)"; fi; \
    if [ -s /run/secrets/keystore ]; then \
      base64 -d /run/secrets/keystore > /tmp/release.jks; \
      export RELEASE_KEYSTORE=/tmp/release.jks RELEASE_KEYSTORE_PASSWORD="$(cat /run/secrets/keystore_password)"; \
      echo "Release key: yes"; \
    else echo "Release key: no (signed with the debug key)"; fi; \
    ./gradlew :app:testDebugUnitTest :app:assembleRelease :app:bundleRelease; \
    rm -f app/google-services.json /tmp/release.jks; \
    mkdir -p /out && cp app/build/outputs/apk/release/app-release.apk /out/ludo-masti.apk \
     && cp app/build/outputs/bundle/release/app-release.aab /out/ludo-masti.aab

############################ 2. apk only ############################
FROM scratch AS apk
COPY --from=builder /out/ludo-masti.apk /ludo-masti.apk
COPY --from=builder /out/ludo-masti.aab /ludo-masti.aab

############################ 3. download server ############################
FROM busybox:1.36-musl AS server
LABEL org.opencontainers.image.title="Ludo Masti" \
      org.opencontainers.image.description="Ludo Masti Android game – serves the APK for download"
RUN adduser -D -H -u 10001 web
COPY docker/index.html docker/icon.png /www/
COPY --from=builder /out/ludo-masti.apk /www/ludo-masti.apk
USER web
EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=3s CMD wget -q -O /dev/null http://127.0.0.1:8080/ || exit 1
CMD ["httpd", "-f", "-v", "-p", "8080", "-h", "/www"]
