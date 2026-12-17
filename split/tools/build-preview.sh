#!/bin/sh
# Isolated development artifacts: no NEMESIS package and no vehicle installation.
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
WORKSPACE=$(CDPATH= cd -- "$PROJECT/.." && pwd)
SDK="$WORKSPACE/.tools/android-sdk"
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/custom-split-preview.XXXXXX")
mkdir -p "$OUT/host/classes" "$OUT/host/dex" "$OUT/addon/classes" "$OUT/addon/dex" "$OUT/addon/gen"
"$SDK/build-tools/36.0.0/aapt" package -f -M "$PROJECT/app/AndroidManifest.xml" -S "$PROJECT/app/res" -I "$SDK/platforms/android-37.0/android.jar" -F "$OUT/host/res.apk"
"$JDK/bin/javac" --release 8 -cp "$SDK/platforms/android-37.0/android.jar" -d "$OUT/host/classes" "$PROJECT/hook/src/splitbar/ThemeModStatusReader.java" $(find "$PROJECT/src" "$PROJECT/sdk/src" "$PROJECT/app/src" -name '*.java')
JAVA_HOME="$JDK" "$SDK/build-tools/36.0.0/d8" --min-api 19 --lib "$SDK/platforms/android-37.0/android.jar" --output "$OUT/host/dex" $(find "$OUT/host/classes" -name '*.class')
cp "$OUT/host/res.apk" "$OUT/host/unsigned.apk"
(cd "$OUT/host/dex" && zip -q -u "$OUT/host/unsigned.apk" classes.dex)
"$SDK/build-tools/36.0.0/aapt" package -f -m -M "$PROJECT/examples/clock/AndroidManifest.xml" -S "$PROJECT/examples/clock/res" -I "$SDK/platforms/android-37.0/android.jar" -J "$OUT/addon/gen" -F "$OUT/addon/res.apk"
"$JDK/bin/javac" --release 8 -cp "$SDK/platforms/android-37.0/android.jar" -d "$OUT/addon/classes" $(find "$PROJECT/sdk/src" "$PROJECT/examples/clock/src" "$OUT/addon/gen" -name '*.java')
JAVA_HOME="$JDK" "$SDK/build-tools/36.0.0/d8" --min-api 19 --lib "$SDK/platforms/android-37.0/android.jar" --output "$OUT/addon/dex" $(find "$OUT/addon/classes" -name '*.class')
cp "$OUT/addon/res.apk" "$OUT/addon/unsigned.apk"
(cd "$OUT/addon/dex" && zip -q -u "$OUT/addon/unsigned.apk" classes.dex)
printf 'Unsigned host and example: %s\n' "$OUT"
