#!/bin/bash
# Install Python packages into the container overlay.
#
# This paper's evaluation harness (eval/evaluate.py) uses only Python 3 standard
# library. No additional packages are required.
#
# Note: Java 17 is bundled with the workspace (method/java/) from the download.sh
# script, which downloads Adoptium JDK directly from GitHub releases. No apt-get
# or package manager needed for Java.

set -e

# uv pip install --system <packages>
# No additional Python packages needed for this paper's evaluation.
# The eval/evaluate.py uses only: subprocess, json, os, sys, tempfile, shutil, pathlib, re