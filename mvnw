#!/usr/bin/env bash
# Lumé Restaurant macOS / Linux Maven Wrapper (Maven 3.9.9)
set -e

if command -v mvn >/dev/null 2>&1; then
    exec mvn "$@"
fi

MAVEN_VERSION="3.9.9"
MAVEN_TAR_URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/${MAVEN_VERSION}/apache-maven-${MAVEN_VERSION}-bin.tar.gz"
WRAPPER_HOME="${HOME}/.m2/wrapper/dists/apache-maven-${MAVEN_VERSION}"
MVN_BIN="${WRAPPER_HOME}/apache-maven-${MAVEN_VERSION}/bin/mvn"

if [ ! -x "$MVN_BIN" ]; then
    echo "[Lume Wrapper] Apache Maven ${MAVEN_VERSION} indiriliyor..."
    mkdir -p "$WRAPPER_HOME"
    TAR_FILE="${WRAPPER_HOME}/apache-maven-${MAVEN_VERSION}-bin.tar.gz"
    if command -v curl >/dev/null 2>&1; then
        curl -fsSL "$MAVEN_TAR_URL" -o "$TAR_FILE"
    elif command -v wget >/dev/null 2>&1; then
        wget -q "$MAVEN_TAR_URL" -O "$TAR_FILE"
    else
        echo "[Lume Wrapper] HATA: curl veya wget bulunamadi. Lutfen Maven kurun (macOS: brew install maven)."
        exit 1
    fi
    tar -xzf "$TAR_FILE" -C "$WRAPPER_HOME"
    rm -f "$TAR_FILE"
    chmod +x "$MVN_BIN"
fi

exec "$MVN_BIN" "$@"
