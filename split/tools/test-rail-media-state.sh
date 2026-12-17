#!/bin/sh
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
OUT=$(mktemp -d "${TMPDIR:-/tmp}/rail-media-state.XXXXXX")
trap 'rm -rf "$OUT"' EXIT
JDK="$PROJECT/../.tools/java-build/jdk-17.0.21+9/Contents/Home"
"$JDK/bin/javac" --release 8 -d "$OUT" "$PROJECT/app/src/kr/blackr/split/climate/RailMediaState.java" "$PROJECT/tests/RailMediaStateTest.java"
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.climate.RailMediaStateTest
