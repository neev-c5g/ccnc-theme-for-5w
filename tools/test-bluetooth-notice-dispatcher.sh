#!/bin/sh
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
JDK="$ROOT/.tools/java-build/jdk-17.0.21+9/Contents/Home/bin"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/bluetooth-dispatch-test.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
"$JDK/javac" -d "$OUT" $(find "$ROOT/ccnc-theme-for-5w/tests/bt-notice-stubs" -name '*.java') "$ROOT/ccnc-theme-for-5w/stubs/hmgapi/hook/ModContext.java" "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/BluetoothConnectionEvents.java" "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/BluetoothNoticeCallerPolicy.java" "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/BluetoothNoticeDeliveryGate.java" "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/BluetoothNoticeEnvelope.java" "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/BluetoothNoticeDispatcher.java" "$ROOT/ccnc-theme-for-5w/tests/bluetooth-tests/BluetoothNoticeDispatcherTest.java"
"$JDK/java" -cp "$OUT" dev.neev.ccnc_media.BluetoothNoticeDispatcherTest
