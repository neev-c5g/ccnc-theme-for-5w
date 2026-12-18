#!/bin/sh
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/split-media-off-lease.XXXXXX")
trap 'rm -rf "$OUT"' EXIT
"$JDK/bin/javac" --release 8 -d "$OUT" $(find "$PROJECT/tests/notice-stubs" "$PROJECT/tests/mediaoff-stubs" -name '*.java') "$PROJECT/hook/src/kr/blackr/split/hook/AirCleaningNotice.java" "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothNoticeWindow.java" "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothConnectionNotice.java" "$PROJECT/hook/src/kr/blackr/split/hook/UiColors.java" "$PROJECT/hook/src/kr/blackr/split/hook/StockNoticeKind.java" "$PROJECT/hook/src/kr/blackr/split/hook/AirCirculationEvent.java" "$PROJECT/hook/src/kr/blackr/split/hook/BluetoothNoticeMessage.java" "$PROJECT/hook/src/kr/blackr/split/hook/MediaOffNoticeLease.java" "$PROJECT/hook/src/kr/blackr/split/hook/MediaOffNoticeSurface.java" "$PROJECT/hook/src/kr/blackr/split/hook/MediaOffStockOriginal.java" "$PROJECT/hook/src/kr/blackr/split/hook/MediaOffNoticeCandidate.java" "$PROJECT/hook/src/kr/blackr/split/hook/MediaOffNoticeRunner.java" "$PROJECT/hook/src/kr/blackr/split/hook/MediaOffEvidencePolicy.java" "$PROJECT/tests/MediaOffNoticeLeaseTest.java" "$PROJECT/tests/MediaOffNoticeSurfaceTest.java" "$PROJECT/tests/MediaOffNoticeCandidateTest.java" "$PROJECT/tests/MediaOffNoticeRunnerTest.java" "$PROJECT/tests/MediaOffEvidencePolicyTest.java"
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.MediaOffNoticeLeaseTest
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.MediaOffNoticeSurfaceTest
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.MediaOffNoticeCandidateTest
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.MediaOffNoticeRunnerTest
"$JDK/bin/java" -cp "$OUT" kr.blackr.split.hook.MediaOffEvidencePolicyTest
