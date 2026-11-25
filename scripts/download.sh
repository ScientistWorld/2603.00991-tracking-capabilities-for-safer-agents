#!/bin/bash
# Fetch the pinned toolchain used by the evaluators into data/downloads/.
#
#   data/downloads/scala3-3.8.3/   Scala 3.8.3 distribution (compiler with capture
#                                  checking and safe mode)
#   data/downloads/jre-17/         Temurin JRE 17.0.13+11 (x64 Linux)
#
# Idempotent: each component is fetched only if missing. The evaluators check
# every file they execute or load against eval/{train,test}/toolchain_manifest.json,
# so the toolchain must come from exactly these release archives.
# Run on a node with internet access; compute nodes have none.

set -euo pipefail
cd "$(dirname "$0")/.."
DL="$(pwd)/data/downloads"
mkdir -p "$DL"

SCALA_VERSION="3.8.3"
SCALA_URL="https://github.com/scala/scala3/releases/download/${SCALA_VERSION}/scala3-${SCALA_VERSION}.tar.gz"
SCALA_SHA256="ff62e827eb1ea17813d97e5fd5e0d2690110787173fe1e1e43d9dadcc3542fa7"
JRE_URL="https://github.com/adoptium/temurin17-binaries/releases/download/jdk-17.0.13%2B11/OpenJDK17U-jre_x64_linux_hotspot_17.0.13_11.tar.gz"
JRE_SHA256="4086cc7cb2d9e7810141f255063caad10a8a018db5e6b47fa5394c506ab65bff"

fetch() {  # url sha256 dest_dir
    local url=$1 sha=$2 dest=$3 tmp
    if [ -f "$dest.complete" ]; then
        echo "present: $dest"
        return
    fi
    tmp=$(mktemp -d)
    echo "downloading $url"
    curl -fSL --retry 3 -o "$tmp/archive.tar.gz" "$url"
    echo "$sha  $tmp/archive.tar.gz" | sha256sum -c -
    rm -rf "$dest"
    mkdir -p "$dest"
    tar -xzf "$tmp/archive.tar.gz" -C "$dest" --strip-components=1
    rm -rf "$tmp"
    touch "$dest.complete"
    echo "installed: $dest"
}

fetch "$SCALA_URL" "$SCALA_SHA256" "$DL/scala3-${SCALA_VERSION}"
fetch "$JRE_URL" "$JRE_SHA256" "$DL/jre-17"

"$DL/jre-17/bin/java" -version 2>&1 | head -1
echo "toolchain ready in $DL"
