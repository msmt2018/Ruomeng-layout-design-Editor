#!/usr/bin/env sh
#
# Gradle 9.7.0 wrapper launcher.
# The official wrapper JAR is stored as base64 and materialized locally.
#
set -eu

APP_HOME=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
WRAPPER_DIR="$APP_HOME/gradle/wrapper"
WRAPPER_JAR="$WRAPPER_DIR/gradle-wrapper.jar"
WRAPPER_B64="$WRAPPER_JAR.base64"
EXPECTED_WRAPPER_SHA256=7a9ce74cff467ca1bf60a4fcd9f05185acceda4d0f382434d393e17864262c5d

if [ ! -f "$WRAPPER_JAR" ]; then
    if [ ! -f "$WRAPPER_B64" ]; then
        echo "Missing Gradle wrapper payload: $WRAPPER_B64" >&2
        exit 1
    fi
    if base64 -d "$WRAPPER_B64" > "$WRAPPER_JAR" 2>/dev/null; then
        :
    elif base64 -D "$WRAPPER_B64" > "$WRAPPER_JAR"; then
        :
    else
        echo "Unable to decode Gradle wrapper JAR payload." >&2
        rm -f "$WRAPPER_JAR"
        exit 1
    fi
fi

if command -v sha256sum >/dev/null 2>&1; then
    ACTUAL_WRAPPER_SHA256=$(sha256sum "$WRAPPER_JAR" | awk '{print $1}')
elif command -v shasum >/dev/null 2>&1; then
    ACTUAL_WRAPPER_SHA256=$(shasum -a 256 "$WRAPPER_JAR" | awk '{print $1}')
else
    echo "sha256sum or shasum is required to verify the Gradle wrapper JAR." >&2
    exit 1
fi

if [ "$ACTUAL_WRAPPER_SHA256" != "$EXPECTED_WRAPPER_SHA256" ]; then
    echo "Gradle wrapper JAR checksum mismatch." >&2
    rm -f "$WRAPPER_JAR"
    exit 1
fi

if [ -n "${JAVA_HOME:-}" ]; then
    JAVA_CMD="$JAVA_HOME/bin/java"
else
    JAVA_CMD=java
fi

exec "$JAVA_CMD" -Dorg.gradle.appname=gradlew \
    -classpath "$WRAPPER_JAR" \
    org.gradle.wrapper.GradleWrapperMain "$@"
