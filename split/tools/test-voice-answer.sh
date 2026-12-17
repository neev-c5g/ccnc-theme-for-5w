#!/bin/sh
# Local test for the "음성 답변" page text helpers. Does not touch a vehicle.
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/split-voice-answer.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
"$JDK/bin/javac" --release 8 -d "$OUT" "$PROJECT/app/src/kr/blackr/split/voice/VoiceAnswerText.java" "$PROJECT/app/src/kr/blackr/split/compass/CompassText.java" "$PROJECT/tests/VoiceAnswerTextTest.java"
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.voice.VoiceAnswerTextTest
