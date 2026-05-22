#!/bin/bash
# Download all data and models needed for this environment.
#
# This paper is about programming language safety — the "data" needed is
# the Scala 3 compiler with capture checking, and the "model" is the
# capability-safe library patterns.
#
# Estimated total download size: ~210MB (Scala 3 ~165MB + JDK 17 ~45MB)
# Estimated disk usage after extraction: ~700MB
#
# Run on a node with internet access to pre-bundle Scala + Java in workspace.
# These are then used by compute nodes (no internet required on compute).

set -e
cd "$(dirname "$0")/.."
WORKSPACE=$(pwd)
DOWNLOAD_DIR="${WORKSPACE}/data/downloads"
mkdir -p "${DOWNLOAD_DIR}"

SCALA_VERSION="3.8.3"
SCALA_DIR="${WORKSPACE}/method/scala"
SCALA_URL="https://github.com/scala/scala3/releases/download/${SCALA_VERSION}/scala3-${SCALA_VERSION}.tar.gz"
SCALA_TARBALL="${DOWNLOAD_DIR}/scala3-${SCALA_VERSION}.tar.gz"

# Java 17: Use bundled Adoptium JDK (no system package manager needed)
JAVA_DIR="${WORKSPACE}/method/java"
JAVA_TARBALL="${DOWNLOAD_DIR}/jdk17.tar.gz"
JAVA_RELEASE_TAG="17.0.13%2B11"
JAVA_ASSET_VERSION="17.0.13_11"
JAVA_DOWNLOAD_URL="https://github.com/adoptium/temurin17-binaries/releases/download/jdk-${JAVA_RELEASE_TAG}/OpenJDK17U-jre_x64_linux_hotspot_${JAVA_ASSET_VERSION}.tar.gz"

echo "=== Downloading Scala 3 ${SCALA_VERSION} ==="
echo "Workspace: ${WORKSPACE}"

# Check if already downloaded
if [ -f "${SCALA_DIR}/bin/scala" ] || [ -f "${SCALA_DIR}/bin/scalac" ]; then
    echo "Scala already downloaded to ${SCALA_DIR}"
else
    mkdir -p "${SCALA_DIR}"
    echo "Downloading from ${SCALA_URL}..."
    if command -v curl &> /dev/null; then
        curl -fSL "${SCALA_URL}" -o "${SCALA_TARBALL}" || {
            echo "curl failed, trying wget..."
            wget -q "${SCALA_URL}" -O "${SCALA_TARBALL}"
        }
    elif command -v wget &> /dev/null; then
        wget -q "${SCALA_URL}" -O "${SCALA_TARBALL}"
    else
        echo "ERROR: Neither curl nor wget available!"
        exit 1
    fi
    echo "Extracting..."
    tar -xzf "${SCALA_TARBALL}" -C "${SCALA_DIR}" --strip-components=1
    rm -f "${SCALA_TARBALL}"
    echo "Scala 3 ${SCALA_VERSION} installed to ${SCALA_DIR}"
fi

# Java 17: Install bundled Adoptium JDK if not present
if [ ! -f "${JAVA_DIR}/bin/java" ]; then
    echo "=== Installing Adoptium JDK 17 ==="
    mkdir -p "${JAVA_DIR}"
    if [ ! -f "${JAVA_TARBALL}" ]; then
        echo "Downloading JDK from ${JAVA_DOWNLOAD_URL}..."
        curl -fSL "${JAVA_DOWNLOAD_URL}" -o "${JAVA_TARBALL}"
    else
        echo "JDK tarball already present at ${JAVA_TARBALL}"
    fi
    echo "Extracting JDK..."
    tar -xzf "${JAVA_TARBALL}" -C "${JAVA_DIR}" --strip-components=1
    rm -f "${JAVA_TARBALL}"
    echo "Adoptium JDK 17 installed to ${JAVA_DIR}"
else
    echo "JDK already available at ${JAVA_DIR}"
fi

# Check if Java is available (prefer bundled, fall back to system)
if [ -f "${JAVA_DIR}/bin/java" ]; then
    export JAVA_HOME="${JAVA_DIR}"
    export PATH="${JAVA_DIR}/bin:${PATH}"
    echo "Using bundled Java from: ${JAVA_HOME}"
elif command -v java &> /dev/null; then
    echo "Using system Java"
else
    echo "WARNING: Java not found. This may cause Scala to fail."
fi

JAVA_VERSION=$(java -version 2>&1 | head -1)
echo "Java version: ${JAVA_VERSION}"

# Test Scala installation
export PATH="${SCALA_DIR}/bin:${PATH}"
echo "Scala installation:"
if [ -f "${SCALA_DIR}/bin/scala" ]; then
    "${SCALA_DIR}/bin/scala" -version 2>&1 | head -3
    "${SCALA_DIR}/bin/scalac" -version 2>&1 | head -3
else
    echo "WARNING: scala binary not found in ${SCALA_DIR}/bin/"
    ls -la "${SCALA_DIR}/bin/" 2>&1 || echo "bin/ directory does not exist"
fi

echo "=== Download complete ==="
