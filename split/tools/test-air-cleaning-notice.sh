#!/bin/sh
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/split-air-notice-test.XXXXXX")
trap 'rm -rf "$OUT"' EXIT
"$JDK/bin/javac" --release 8 -d "$OUT" $(find "$PROJECT/tests/notice-stubs" -name '*.java') "$PROJECT/hook/src/kr/blackr/split/hook/AirCleaningNotice.java" "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothNoticeWindow.java" "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothConnectionNotice.java" "$PROJECT/hook/src/kr/blackr/split/hook/UiColors.java" "$PROJECT/hook/src/kr/blackr/split/hook/StockNoticeKind.java" "$PROJECT/hook/src/kr/blackr/split/hook/AirCirculationEvent.java" "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothNoticeMessage.java" "$PROJECT/hook/src/kr/blackr/split/hook/AirBlockNotice.java" "$PROJECT/tests/AirCleaningNoticeTest.java" "$PROJECT/tests/AirBlockNoticeTest.java" "$PROJECT/tests/AirNoticeGeometryTest.java" "$PROJECT/tests/AirNoticeRuntimeGeometryTest.java"
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.AirCleaningNoticeTest
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.AirBlockNoticeTest
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.AirNoticeGeometryTest
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.AirNoticeRuntimeGeometryTest
