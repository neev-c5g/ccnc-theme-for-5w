#!/bin/sh
# Replays the car's window layer orders (voice under the map with the theme bar in between). No vehicle.
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/split-voice-layers.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
"$JDK/bin/javac" --release 8 -d "$OUT" "$PROJECT/tests/VoiceLayerOrderTest.java"
"$JDK/bin/java" -cp "$OUT" -ea VoiceLayerOrderTest
