#!/bin/sh
# Local experiment only. Does not install, restart or publish anything.
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
SDK="$WORKSPACE/.tools/android-sdk"
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
HMG="$WORKSPACE/analysis/hmgapi-v1.0.2-official/source/HMG-API-1.0.2"
KEYDIR="$WORKSPACE/ccnc-theme-for-5w/local/taximeter-test"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/custom-split-experiment.XXXXXX")
# Both scripts produce isolated output paths and do not modify a vehicle.
PREVIEW=$(sh "$PROJECT/tools/build-preview.sh" | sed -n 's/^Unsigned host and example: //p')
METER=$(sh "$WORKSPACE/ccnc-theme-for-5w/research/taximeter/build-prototype.sh" | sed -n 's/^Local test mod (not a release): //p')
[ -f "$PREVIEW/host/unsigned.apk" ] && [ -f "$METER" ]
mkdir -p "$OUT/mod/app" "$OUT/classes" "$OUT/dex"
cp "$METER" "$OUT/taximeter-test.zip"
export TAXIMETER_TEST_PASSWORD="$(cat "$KEYDIR/app-password")"
"$SDK/build-tools/36.0.0/zipalign" -f 4 "$PREVIEW/host/unsigned.apk" "$OUT/host-aligned.apk"
JAVA_HOME="$JDK" "$SDK/build-tools/36.0.0/apksigner" sign --ks "$KEYDIR/app.p12" --ks-key-alias test --ks-pass env:TAXIMETER_TEST_PASSWORD --key-pass env:TAXIMETER_TEST_PASSWORD --out "$OUT/mod/app/CustomSplit.apk" "$OUT/host-aligned.apk"
RUNTIME=$(dirname "$METER")/runtime-classes
"$JDK/bin/javac" --release 8 -cp "$SDK/platforms/android-37.0/android.jar:$RUNTIME" -d "$OUT/classes" "$WORKSPACE/ccnc-theme-for-5w/src/dev/neev/ccnc_media/AppSlotSheet.java" "$WORKSPACE/ccnc-theme-for-5w/src/dev/neev/ccnc_media/UiStyle.java" "$PROJECT"/hook/src/kr/blackr/split/hook/AirCleaningNotice.java "$PROJECT"/hook/src/kr/blackr/split/hook/BluetoothNoticeMessage.java "$PROJECT"/hook/src/kr/blackr/split/hook/BluetoothNoticeEvent.java "$PROJECT"/hook/src/kr/blackr/split/hook/AirCirculationEvent.java "$PROJECT"/hook/src/kr/blackr/split/hook/BluetoothConnectionNotice.java "$PROJECT"/hook/src/kr/blackr/split/hook/BluetoothNoticeWindow.java "$PROJECT"/hook/src/kr/blackr/split/hook/BluetoothNoticeHost.java "$PROJECT"/hook/src/kr/blackr/split/hook/MediaOffNoticeLease.java "$PROJECT"/hook/src/kr/blackr/split/hook/MediaOffNoticeSurface.java "$PROJECT"/hook/src/kr/blackr/split/hook/MediaOffStockOriginal.java "$PROJECT"/hook/src/kr/blackr/split/hook/MediaOffNoticeCandidate.java "$PROJECT"/hook/src/kr/blackr/split/hook/MediaOffNoticeRunner.java "$PROJECT"/hook/src/kr/blackr/split/hook/MediaOffEvidencePolicy.java "$PROJECT"/hook/src/kr/blackr/split/hook/CameraVisibilityLease.java "$PROJECT"/hook/src/kr/blackr/split/hook/ReverseEvidenceLease.java "$PROJECT"/hook/src/kr/blackr/split/hook/MediaOffNoticeHook.java "$PROJECT"/hook/src/kr/blackr/split/hook/AirBlockNotice.java "$PROJECT"/hook/src/kr/blackr/split/hook/StockGripInputLease.java "$PROJECT"/hook/src/kr/blackr/split/hook/StockGripGeometry.java "$PROJECT"/hook/src/kr/blackr/split/hook/StockPanelCover.java "$PROJECT"/hook/src/kr/blackr/split/hook/OpeningDrawObserver.java "$PROJECT"/hook/src/kr/blackr/split/hook/StockPanelEntry.java "$PROJECT"/hook/src/kr/blackr/split/hook/ClimatePopupFinish.java "$PROJECT"/hook/src/kr/blackr/split/hook/RailApps.java "$PROJECT"/hook/src/kr/blackr/split/hook/AppsPickerGeometry.java "$PROJECT"/src/kr/blackr/split/core/PanelAutoClosePolicy.java "$PROJECT"/src/kr/blackr/split/core/PanelRailState.java "$PROJECT"/src/kr/blackr/split/core/ClimatePanelOwnership.java "$PROJECT"/src/kr/blackr/split/core/ClimateRailRestore.java "$PROJECT"/src/kr/blackr/split/core/MediaUsePolicy.java "$PROJECT"/src/kr/blackr/split/core/PhoneState.java "$PROJECT"/hook/src/kr/blackr/split/hook/StockCallGuard.java "$PROJECT"/hook/src/kr/blackr/split/hook/StockPhoneFeed.java "$PROJECT"/hook/src/kr/blackr/split/hook/StockPhoneEndControl.java "$PROJECT"/hook/src/kr/blackr/split/hook/StockIncomingActions.java "$PROJECT"/hook/src/kr/blackr/split/hook/StockPhoneUiProbe.java "$PROJECT"/hook/src/kr/blackr/split/hook/PanelHeightLease.java "$PROJECT"/hook/src/splitbar/*.java "$PROJECT"/hook/src/kr/blackr/split/media/*.java "$PROJECT"/hook/src/splitmedia/*.java "$PROJECT"/app/src/kr/blackr/split/media/*.java "$PROJECT"/app/src/kr/blackr/split/climate/*.java "$PROJECT"/app/src/kr/blackr/split/phone/PhoneCard.java "$PROJECT"/app/src/kr/blackr/split/phone/PhonePanelOverlay.java "$PROJECT"/app/src/kr/blackr/split/phone/PhoneReplyPanel.java "$PROJECT"/app/src/kr/blackr/split/phone/QuickReplyList.java "$PROJECT"/app/src/kr/blackr/split/addons/*.java "$PROJECT"/sdk/src/kr/blackr/split/sdk/*.java
JAVA_HOME="$JDK" "$SDK/build-tools/36.0.0/d8" --min-api 19 --lib "$SDK/platforms/android-37.0/android.jar" --classpath "$RUNTIME" --output "$OUT/dex" $(find "$OUT/classes" -name '*.class')
(cd "$OUT/dex" && zip -q "$OUT/mod/hooks.jar" classes.dex)
cp "$PROJECT/mod.json" "$OUT/mod/mod.json"
"$JDK/bin/java" -cp "$WORKSPACE/simulation_source/build/signclasses" hmgapi.engine.Signing sign "$OUT/mod" "$KEYDIR/mod.key" >/dev/null
"$JDK/bin/java" -cp "$WORKSPACE/simulation_source/build/signclasses" hmgapi.engine.Signing verify "$OUT/mod"
(cd "$OUT/mod" && zip -q -r "$OUT/custom-split-test.zip" .)
printf 'Local custom host (not a release): %s\n' "$OUT/custom-split-test.zip"
printf 'Local taximeter (not a release): %s\n' "$OUT/taximeter-test.zip"
