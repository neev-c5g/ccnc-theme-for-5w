#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
JDK="$ROOT/.tools/java-build/jdk-17.0.21+9/Contents/Home/bin"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/smart-vent-dispatch.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
"$JDK/javac" -d "$OUT" $(find "$ROOT/ccnc-theme-for-5w/tests/bt-notice-stubs" -name '*.java') \
  "$ROOT/ccnc-theme-for-5w/stubs/hmgapi/hook/ModContext.java" \
  "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/BluetoothConnectionEvents.java" \
  "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/DatcAirNoticePolicy.java" \
  "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/RightNoticeEvent.java" \
  "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/RightNoticeDelivery.java" \
  "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/SmartVentNoticePolicy.java" \
  "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/SmartVentNoticeDispatcher.java" \
  "$ROOT/ccnc-theme-for-5w/tests/bluetooth-tests/SmartVentNoticeDispatcherTest.java"
"$JDK/java" -cp "$OUT" dev.neev.ccnc_media.SmartVentNoticeDispatcherTest
