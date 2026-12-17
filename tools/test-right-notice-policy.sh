#!/bin/sh
set -eu
root=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
tmp=$(mktemp -d "${TMPDIR:-/tmp}/right-notice-test.XXXXXX")
trap 'rm -rf "$tmp"' EXIT HUP INT TERM
jdk="$root/../.tools/java-build/jdk-17.0.21+9/Contents/Home/bin"
"$jdk/javac" -encoding UTF-8 -d "$tmp" \
  "$root/src/dev/neev/ccnc_media/BluetoothConnectionEvents.java" \
  "$root/src/dev/neev/ccnc_media/DatcAirNoticePolicy.java" \
  "$root/src/dev/neev/ccnc_media/RightNoticeEvent.java" \
  "$root/src/dev/neev/ccnc_media/RightNoticeDelivery.java" \
  "$root/tests/RightNoticePolicyTest.java"
"$jdk/java" -cp "$tmp" dev.neev.ccnc_media.RightNoticePolicyTest
