#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
jar=$(mktemp --suffix=.jar)
trap 'rm -f "$jar"' EXIT
kotlinc app/src/main/java/com/example/pixelforge/PixelLogic.kt tests/PixelLogicTest.kt -include-runtime -d "$jar"
java -jar "$jar"
