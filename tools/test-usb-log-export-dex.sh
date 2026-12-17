#!/bin/sh
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
WORKSPACE=$(dirname "$PROJECT")
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home"
SDK="$WORKSPACE/.tools/android-sdk"
EXT="$SDK/cmdline-tools/latest/lib/external"
DEXLIB="$EXT/com/android/tools/smali/smali-dexlib2/3.0.9/smali-dexlib2-3.0.9.jar"
GUAVA="$EXT/com/google/guava/guava/33.4.0-jre/guava-33.4.0-jre.jar"
INPUT=${1:?usage: test-usb-log-export-dex.sh installed-backup.dex [output.dex]}
OUT=$(mktemp -d "${TMPDIR:-/tmp}/ccnc-usb-logs.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
mkdir "$OUT/classes" "$OUT/dex"
"$JDK/bin/javac" -source 8 -target 8 -d "$OUT/classes" "$PROJECT/src/dev/neev/ccnc_media/BoundedEventStore.java"
JAVA_HOME="$JDK" "$SDK/build-tools/36.0.0/d8" --min-api 19 --lib "$SDK/platforms/android-37.0/android.jar" --output "$OUT/dex" "$OUT/classes/dev/neev/ccnc_media/BoundedEventStore.class" "$OUT/classes/dev/neev/ccnc_media/BoundedEventStore\$Event.class"
CP="$DEXLIB:$GUAVA"
"$JDK/bin/javac" -cp "$CP" -d "$OUT" "$PROJECT/tools/Merge.java" "$PROJECT/tools/tests/UsbLogExportDexTest.java"
"$JDK/bin/java" -cp "$OUT:$CP" Merge "$INPUT" "$OUT/dex/classes.dex" "$OUT/merged.dex"
"$JDK/bin/java" -cp "$OUT:$CP" UsbLogExportDexTest "$INPUT" "$OUT/merged.dex"
if [ "$#" -ge 2 ]; then cp "$OUT/merged.dex" "$2"; fi
