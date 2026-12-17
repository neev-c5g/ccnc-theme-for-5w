#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
JDK="$ROOT/../.tools/java-build/jdk-17.0.21+9/Contents/Home/bin"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/reverse-evidence.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
"$JDK/javac" --release 8 -d "$OUT" "$ROOT/hook/src/kr/blackr/split/hook/ReverseEvidenceLease.java" "$ROOT/tests/ReverseEvidenceLeaseTest.java"
"$JDK/java" -cp "$OUT" kr.blackr.split.hook.ReverseEvidenceLeaseTest
