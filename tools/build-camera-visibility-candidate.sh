#!/bin/sh
# Read-only candidate build. Does not connect to or modify any device.
set -eu
ROOT=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
BASE=${1:-/private/tmp/mediaoff-suppress-isolated/ccnc-mediaoff-disabled.zip}
EXPECTED=b35b481085e24e6ce4680ef6262e0a697df0039ab9d1f640755e3a27f0ca6075
[ -f "$BASE" ] || { echo "baseline missing" >&2;exit 1; }
[ "$(shasum -a 256 "$BASE" | cut -d ' ' -f 1)" = "$EXPECTED" ] || { echo "unexpected baseline" >&2;exit 1; }
SDK="$ROOT/.tools/android-sdk"; JDK="$ROOT/.tools/java-build/jdk-17.0.21+9/Contents/Home"
HMG="$ROOT/analysis/hmgapi-v1.0.2-official/source/HMG-API-1.0.2/core/runtime/java"
external="$SDK/cmdline-tools/latest/lib/external"
cp="$external/com/android/tools/smali/smali-dexlib2/3.0.9/smali-dexlib2-3.0.9.jar:$external/com/android/tools/smali/smali-util/3.0.9/smali-util-3.0.9.jar:$external/com/google/guava/guava/33.4.0-jre/guava-33.4.0-jre.jar:$external/com/google/guava/failureaccess/1.0.2/failureaccess-1.0.2.jar"
out=$(mktemp -d "${TMPDIR:-/tmp}/ccnc-camera-visibility.XXXXXX")
mkdir -p "$out/classes" "$out/dex" "$out/patch" "$out/hook" "$out/package"
"$JDK/bin/javac" --release 8 -cp "$SDK/platforms/android-37.0/android.jar" -sourcepath "$HMG" -d "$out/classes" \
 "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/CameraVisibilityPolicy.java" \
 "$ROOT/ccnc-theme-for-5w/src/dev/neev/ccnc_media/CameraVisibilityObserver.java"
JAVA_HOME="$JDK" "$SDK/build-tools/36.0.0/d8" --min-api 19 --lib "$SDK/platforms/android-37.0/android.jar" \
 --classpath "$out/classes" --output "$out/dex" "$out/classes"/dev/neev/ccnc_media/CameraVisibility*.class
unzip -p "$BASE" hooks.jar > "$out/baseline.jar"
unzip -p "$out/baseline.jar" classes.dex > "$out/baseline.dex"
"$JDK/bin/javac" -cp "$cp" -d "$out/patch" "$ROOT/ccnc-theme-for-5w/tools/PatchCameraVisibility.java"
"$JDK/bin/java" -cp "$out/patch:$cp" PatchCameraVisibility "$out/baseline.dex" "$out/dex/classes.dex" "$out/hook/classes.dex"
unzip -q "$BASE" -d "$out/package"
(cd "$out/hook" && zip -q -j "$out/package/hooks.jar" classes.dex)
"$JDK/bin/java" -cp "$ROOT/simulation_source/build/signclasses" hmgapi.engine.Signing sign "$out/package" "$ROOT/simulation_source/build/blackr-signing.key"
"$JDK/bin/java" -cp "$ROOT/simulation_source/build/signclasses" hmgapi.engine.Signing verify "$out/package"
(cd "$out/package" && zip -q -r "$out/camera-visibility-candidate.zip" .)
python3 - "$BASE" "$out/camera-visibility-candidate.zip" <<'PY'
import hashlib,sys,zipfile
with zipfile.ZipFile(sys.argv[1]) as before,zipfile.ZipFile(sys.argv[2]) as after:
 a={x for x in before.namelist() if not x.endswith('/')};b={x for x in after.namelist() if not x.endswith('/')}
 assert a==b,(a-b,b-a)
 for name in a:
  if name=='hooks.jar' or name.startswith('META-HMGAPI/'):continue
  assert hashlib.sha256(before.read(name)).digest()==hashlib.sha256(after.read(name)).digest(),name
 print('All non-hook package files match baseline')
PY
printf 'Observer candidate: %s\n' "$out/camera-visibility-candidate.zip"
shasum -a 256 "$out/camera-visibility-candidate.zip"
