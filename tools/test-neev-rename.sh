#!/bin/sh
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
WORKSPACE=$(dirname "$PROJECT")
JDK="$WORKSPACE/.tools/java-build/jdk-17.0.21+9/Contents/Home/bin"
DEXLIB="$WORKSPACE/.tools/android-sdk/cmdline-tools/latest/lib/external/com/android/tools/smali/smali-dexlib2/3.0.9/smali-dexlib2-3.0.9.jar"
GUAVA="$WORKSPACE/.tools/android-sdk/cmdline-tools/latest/lib/external/com/google/guava/guava/33.4.0-jre/guava-33.4.0-jre.jar"
OUT=$(mktemp -d "${TMPDIR:-/tmp}/ccnc-neev-rename.XXXXXX")
trap 'rm -rf "$OUT"' EXIT HUP INT TERM
"$JDK/javac" -source 8 -target 8 -d "$OUT" \
  "$PROJECT/src/dev/neev/ccnc_media/BoundedEventStore.java" \
  "$PROJECT/tests/LogMigrationTest.java"
"$JDK/java" -cp "$OUT" dev.neev.ccnc_media.LogMigrationTest
"$JDK/javac" -cp "$DEXLIB:$GUAVA" -d "$OUT" \
  "$PROJECT/tools/Merge.java" "$PROJECT/tools/tests/MergeRenameTest.java"
"$JDK/java" -cp "$OUT:$DEXLIB:$GUAVA" MergeRenameTest
