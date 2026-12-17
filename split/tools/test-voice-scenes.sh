#!/bin/sh
# Replays the car's voice scene orders through VoiceSceneGate. Does not touch a vehicle.
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/split-voice-scenes.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
"$JDK/bin/javac" --release 8 -d "$OUT" "$PROJECT/hook/src/kr/blackr/split/hook/VoiceSceneGate.java" "$PROJECT/tests/VoiceSceneGateTest.java"
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.VoiceSceneGateTest
