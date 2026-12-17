#!/bin/sh
# Local tests for relayed stock notices (CarPlay connection, smart ventilation,
# driver position memory). Does not touch a vehicle.
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
SDK="$WORKSPACE/.tools/android-sdk/platforms/android-37.0/android.jar"
HMG="$WORKSPACE/analysis/hmgapi-v1.0.2-official/source/HMG-API-1.0.2/core/runtime/java"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/split-stock-notice.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
H="$PROJECT/hook/src/kr/blackr/split/hook"
"$JDK/bin/javac" --release 8 -d "$OUT" $(find "$PROJECT/tests/notice-stubs" -name '*.java') \
  "$H/AirCleaningNotice.java" "$H/AirCirculationEvent.java" "$H/BluetoothNoticeMessage.java" \
  "$H/BluetoothNoticeEvent.java" "$H/BluetoothConnectionNotice.java" "$PROJECT/hook/src/kr/blackr/split/hook/UiColors.java" "$H/BluetoothNoticeHost.java" \
  "$H/BluetoothNoticeWindow.java" "$H/StockNoticeKind.java" "$H/StockNoticeHost.java" \
  "$PROJECT/tests/BluetoothConnectionNoticeTest.java" "$PROJECT/tests/BluetoothNoticeHostTest.java" \
  "$PROJECT/tests/StockNoticeHostTest.java"
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.StockNoticeHostTest
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.BluetoothConnectionNoticeTest
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.BluetoothNoticeHostTest
# Android SDK + HMG-API hook runtime compilation of the sender side.
mkdir -p "$OUT/hmg" "$OUT/sdk"
"$JDK/bin/javac" --release 8 -nowarn -cp "$SDK" -d "$OUT/hmg" $(find "$HMG" -name '*.java' ! -name MicomWatch.java ! -path '*/vehicle/*') >/dev/null 2>&1 \
  || "$JDK/bin/javac" --release 8 -nowarn -cp "$SDK" -d "$OUT/hmg" $(find "$HMG/hmgapi/hook" -name '*.java')
"$JDK/bin/javac" --release 8 -cp "$SDK:$OUT/hmg" -d "$OUT/sdk" \
  "$H/StockNoticeKind.java" "$H/StockNoticeRelay.java" "$H/StockNoticeHost.java" "$H/ConnectedOsdHook.java" "$H/IncomingCallBanner.java" \
  "$H/AirCleaningNotice.java" "$H/AirCirculationEvent.java" "$H/BluetoothNoticeMessage.java" \
  "$H/BluetoothNoticeEvent.java" "$H/BluetoothConnectionNotice.java" "$PROJECT/hook/src/kr/blackr/split/hook/UiColors.java" "$H/BluetoothNoticeHost.java" "$H/BluetoothNoticeWindow.java"
echo 'Stock notice Android SDK compilation passed'
