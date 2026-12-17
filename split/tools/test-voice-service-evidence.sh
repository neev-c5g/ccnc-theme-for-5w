#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
JDK="$ROOT/../.tools/java-build/jdk-17.0.21+9/Contents/Home/bin"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/voice-evidence.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
"$JDK/javac" --release 8 -d "$OUT" $(find "$ROOT/tests/voice-service-stubs" -name '*.java') \
 "$ROOT/hook/src/kr/blackr/split/hook/VoiceServiceEvidence.java" "$ROOT/tests/VoiceServiceEvidenceTest.java"
"$JDK/java" -cp "$OUT" kr.blackr.split.hook.VoiceServiceEvidenceTest
