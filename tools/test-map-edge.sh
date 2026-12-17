#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
JDK="$ROOT/../.tools/java-build/jdk-17.0.21+9/Contents/Home"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/ccnc-map-edge.XXXXXX")
trap 'rm -rf "$OUT"' EXIT
"$JDK/bin/javac" --release 8 -d "$OUT" $(find "$ROOT/tests/map-edge-stubs" -name '*.java') "$ROOT/src/dev/neev/ccnc_media/MapPointEdgeGeometry.java" "$ROOT/src/dev/neev/ccnc_media/MapPointEdgeCover.java" "$ROOT/tests/MapPointEdgeGeometryTest.java"
"$JDK/bin/java" -cp "$OUT" dev.neev.ccnc_media.MapPointEdgeGeometryTest
"$JDK/bin/java" -cp "$OUT" dev.neev.ccnc_media.MapPointEdgeCoverTest
