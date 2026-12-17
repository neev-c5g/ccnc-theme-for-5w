#!/bin/sh
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
SDK="$WORKSPACE/.tools/android-sdk/platforms/android-37.0/android.jar"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/split-bt-notice.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
"$JDK/bin/javac" --release 8 -d "$OUT" $(find "$PROJECT/tests/notice-stubs" -name '*.java') \
  "$PROJECT/hook/src/kr/blackr/split/hook/AirCleaningNotice.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/AirCirculationEvent.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/StockNoticeKind.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothNoticeMessage.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothNoticeEvent.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothConnectionNotice.java" "$PROJECT/hook/src/kr/blackr/split/hook/UiColors.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothNoticeHost.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothNoticeWindow.java" \
  "$PROJECT/tests/BluetoothConnectionNoticeTest.java" \
  "$PROJECT/tests/BluetoothNoticeHostTest.java" \
  "$PROJECT/tests/BluetoothNoticeWindowTest.java"
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.BluetoothConnectionNoticeTest
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.BluetoothNoticeHostTest
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.BluetoothNoticeWindowTest
mkdir -p "$OUT/sdk"
"$JDK/bin/javac" --release 8 -cp "$SDK" -d "$OUT/sdk" \
  "$PROJECT/hook/src/kr/blackr/split/hook/AirCleaningNotice.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/AirCirculationEvent.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/StockNoticeKind.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothNoticeMessage.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothNoticeEvent.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothConnectionNotice.java" "$PROJECT/hook/src/kr/blackr/split/hook/UiColors.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothNoticeHost.java" \
  "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothNoticeWindow.java"
echo 'Bluetooth notice Android SDK compilation passed'
