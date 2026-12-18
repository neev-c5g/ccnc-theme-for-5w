#!/bin/sh
# Exercise the pinned DiPO adapter and partial playback broadcasts without a vehicle.
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/split-carplay-tests.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
"$JDK/bin/javac" --release 8 -d "$OUT" \
  "$PROJECT/tests/carplay-stubs/com/daudio/app/dipo/service/DipoService.java" \
  "$PROJECT/tests/carplay-stubs/android/content/Intent.java" \
  "$PROJECT/tests/carplay-stubs/android/os/Bundle.java" \
  "$PROJECT/hook/src/kr/blackr/split/media/CarPlayTransport.java" \
  "$PROJECT/hook/src/splitmedia/MediaSnapshot.java" \
  "$PROJECT/hook/src/splitmedia/MediaState.java" \
  "$PROJECT/hook/src/splitmedia/StockMediaAdapter.java" \
  "$PROJECT/tests/CarPlayTransportTest.java" \
  "$PROJECT/hook/src/kr/blackr/split/media/CarPlayCallKey.java" \
  "$PROJECT/tests/CarPlayCallKeyTest.java" \
  "$PROJECT/tests/CarPlayPartialStateTest.java"
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.media.CarPlayTransportTest
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.media.CarPlayCallKeyTest
"$JDK/bin/java" -cp "$OUT" splitmedia.CarPlayPartialStateTest
printf '%s\n' 'CarPlayPartialStateTest PASS: partial metadata preserves playback state'
