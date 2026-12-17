#!/bin/sh
# Compare all external DEX method, field, type and string references in the
# replaced warmer/StockPanelEntry class family. No vehicle connection required.
set -eu
if [ "$#" -ne 2 ]; then
  echo "Usage: $0 installed-baseline.dex warmer-candidate.dex" >&2
  exit 2
fi
root=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
external="$root/.tools/android-sdk/cmdline-tools/latest/lib/external"
jdk="$root/.tools/java-build/jdk-17.0.21+9/Contents/Home/bin"
classpath="$external/com/android/tools/smali/smali-dexlib2/3.0.9/smali-dexlib2-3.0.9.jar:$external/com/android/tools/smali/smali-util/3.0.9/smali-util-3.0.9.jar:$external/com/google/guava/guava/33.4.0-jre/guava-33.4.0-jre.jar:$external/com/google/guava/failureaccess/1.0.2/failureaccess-1.0.2.jar"
work=$(mktemp -d "${TMPDIR:-/tmp}/warmer-reference-audit.XXXXXX")
trap 'rm -rf "$work"' EXIT HUP INT TERM
"$jdk/javac" -cp "$classpath" -d "$work" "$root/ccnc-custom-split/tools/CompareWarmerExternalReferences.java"
"$jdk/java" -cp "$classpath:$work" CompareWarmerExternalReferences "$1" "$2"
