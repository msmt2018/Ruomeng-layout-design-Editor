#!/usr/bin/env sh
#
# Gradle 9.9.2 wrapper launcher.
# The official wrapper JAR is stored as base64 so this repository can bootstrap
# it through GitHub's text-file API; the verified JAR is materialized locally.
#
set -eu

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
WRAPPER_DIR="$APP_HOME/gradle/wrapper"
WRAPPER_JAR="$WRAPPER_DIR/gradle-wrapper.jar"
WRAPPER_B64="$WRAPPER_JAR.base64"

if [ ! -f "$WRAPPER_JAR" ]; then
    if [ ! -f "$WRAPPER_B64" ]; then
        echo "Missing Gradle wrapper payload: $WRAPPER_B64" >&2
        exit 1
    fi
    if command -v base64 >/dev/null 2>&1; then
        base64 --decode "$WRAPPER_B64" > "$WRAPPER_JAR"
    elif command -v openssl >/dev/null 2>&1; then
        openssl base64 -d -A -in "$WRAPPER_B64" -out "$WRAPPER_JAR"
    else
        echo "The base64 utility or OpenSSL is required to initialize Gradle Wrapper." >&2
        exit 1
    fi
fi

if [ -n "${JAVA_HOME:-}" ]; then
    JAVA_CMD="$JAVA_HOME/bin/java"
else
    JAVA_CMD=java
fi

exec "$JAVA_CMD" ${JAVA_OPTS:-} ${GRADLE_OPTS:-} \
    -Dorg.gradle.appname=gradlew \
    -classpath "$WRAPPER_JAR" \
    org.gradle.wrapper.GradleWrapperMain "$@"
