#!/bin/sh
# Builds a signed HMG-API mod zip for custom-split-main from the current source.
# Local only: does not install, restart or publish anything.
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
SDK="$WORKSPACE/.tools/android-sdk"
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
HMG="$WORKSPACE/analysis/hmgapi-v1.0.2-official/source/HMG-API-1.0.2/core/runtime/java"
KEYDIR="$WORKSPACE/ccnc-theme-for-5w/local/taximeter-test"
VERSION=$(sed -n 's/.*"version": "\([^"]*\)".*/\1/p' "$PROJECT/mod.json")
DEST="$PROJECT/dist/candidate"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/custom-split-candidate.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
PREVIEW=$(sh "$PROJECT/tools/build-preview.sh" | sed -n 's/^Unsigned host and example: //p')
[ -f "$PREVIEW/host/unsigned.apk" ]
mkdir -p "$OUT/mod/app" "$OUT/classes" "$OUT/dex" "$OUT/runtime" "$DEST"
"$JDK/bin/javac" --release 8 -nowarn -cp "$SDK/platforms/android-37.0/android.jar" -d "$OUT/runtime" \
  $(find "$HMG" -name '*.java' ! -path '*/vehicle/*') >/dev/null 2>&1 \
  || "$JDK/bin/javac" --release 8 -nowarn -cp "$SDK/platforms/android-37.0/android.jar" -d "$OUT/runtime" $(find "$HMG/hmgapi/hook" -name '*.java')
export TAXIMETER_TEST_PASSWORD="$(cat "$KEYDIR/app-password")"
"$SDK/build-tools/36.0.0/zipalign" -f 4 "$PREVIEW/host/unsigned.apk" "$OUT/host-aligned.apk"
JAVA_HOME="$JDK" "$SDK/build-tools/36.0.0/apksigner" sign --ks "$KEYDIR/app.p12" --ks-key-alias test \
  --ks-pass env:TAXIMETER_TEST_PASSWORD --key-pass env:TAXIMETER_TEST_PASSWORD \
  --out "$OUT/mod/app/CustomSplit.apk" "$OUT/host-aligned.apk"
rm -rf "$PREVIEW"
# Hook jar: every hook source plus the shared core/app classes it references.
"$JDK/bin/javac" --release 8 -nowarn -cp "$SDK/platforms/android-37.0/android.jar:$OUT/runtime" -d "$OUT/classes" \
  "$WORKSPACE/ccnc-theme-for-5w-neev/src/dev/neev/ccnc_media/AppSlotSheet.java" "$WORKSPACE/ccnc-theme-for-5w-neev/src/dev/neev/ccnc_media/UiStyle.java" \
  $(find "$PROJECT/hook/src" "$PROJECT/src" "$PROJECT/sdk/src" -name '*.java') \
  $(find "$PROJECT/app/src/kr/blackr/split/media" "$PROJECT/app/src/kr/blackr/split/climate" "$PROJECT/app/src/kr/blackr/split/addons" -name '*.java') \
  "$PROJECT/app/src/kr/blackr/split/phone/PhoneCard.java" "$PROJECT/app/src/kr/blackr/split/phone/PhonePanelOverlay.java" \
  "$PROJECT/app/src/kr/blackr/split/phone/PhoneReplyPanel.java" "$PROJECT/app/src/kr/blackr/split/phone/QuickReplyList.java" \
  "$PROJECT/app/src/kr/blackr/split/voice/VoiceAnswerCard.java" "$PROJECT/app/src/kr/blackr/split/voice/VoiceAnswerText.java"
JAVA_HOME="$JDK" "$SDK/build-tools/36.0.0/d8" --min-api 19 --lib "$SDK/platforms/android-37.0/android.jar" \
  --classpath "$OUT/runtime" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex" && zip -q "$OUT/mod/hooks.jar" classes.dex)
cp "$PROJECT/mod.json" "$OUT/mod/mod.json"
"$JDK/bin/java" -cp "$WORKSPACE/simulation_source/build/signclasses" hmgapi.engine.Signing sign "$OUT/mod" "$KEYDIR/mod.key" >/dev/null
"$JDK/bin/java" -cp "$WORKSPACE/simulation_source/build/signclasses" hmgapi.engine.Signing verify "$OUT/mod"
ZIP="$DEST/custom-split-main-$VERSION.zip"
rm -f "$ZIP"
(cd "$OUT/mod" && zip -q -r "$ZIP" .)
shasum -a 256 "$ZIP"
printf 'Candidate (not installed): %s\n' "$ZIP"
