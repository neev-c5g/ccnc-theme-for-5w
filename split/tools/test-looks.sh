#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
JDK="$ROOT/../.tools/java-build/jdk-17.0.21+9/Contents/Home/bin"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/looks.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
"$JDK/javac" -d "$OUT" $(find "$ROOT/tests/looks-stubs" -name '*.java') \
 "$ROOT/app/src/kr/blackr/split/Looks.java" "$ROOT/tests/LooksTest.java"
"$JDK/java" -cp "$OUT" kr.blackr.split.LooksTest
