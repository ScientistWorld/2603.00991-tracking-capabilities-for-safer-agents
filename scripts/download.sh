#!/bin/bash
# Download all data and models needed for this environment.
#
# This paper is about programming language safety — the "data" needed is
# the Scala 3 compiler with capture checking, and the "model" is the
# capability-safe library patterns.
#
# Estimated total download size: ~150MB (Scala 3 distribution)
# Estimated disk usage after extraction: ~500MB
#
# Run on a node with internet access BEFORE building the container
# or submitting compute jobs.

set -e
cd "$(dirname "$0")/.."
WORKSPACE=$(pwd)

SCALA_VERSION="3.8.3"
SCALA_DIR="${WORKSPACE}/method/scala"
SCALA_URL="https://github.com/scala/scala3/releases/download/${SCALA_VERSION}/scala3-${SCALA_VERSION}.tar.gz"
SCALA_TARBALL="/tmp/scala3-${SCALA_VERSION}.tar.gz"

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

# Check if Java is available
if ! command -v java &> /dev/null; then
    echo "WARNING: Java not found. Installing OpenJDK 17..."
    if command -v apt-get &> /dev/null; then
        apt-get update -qq && apt-get install -y -qq openjdk-17-jdk-headless
    elif command -v yum &> /dev/null; then
        yum install -y java-17-openjdk-headless
    else
        echo "ERROR: Cannot install Java - no package manager found"
        echo "Java is required for Scala 3"
        exit 1
    fi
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
