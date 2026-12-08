#!/usr/bin/env python3
"""Build the route bar against the signed release baseline."""
import base64
import argparse
import hashlib
import io
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parents[1]
WORKSPACE = ROOT.parent
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--release-base", type=Path, required=True)
parser.add_argument("--key", type=Path, required=True)
parser.add_argument("--workspace", type=Path, default=WORKSPACE, help="Directory containing .tools and simulation_source")
args = parser.parse_args()
tools = args.workspace / ".tools"
jdk = tools / "java-build/jdk-17.0.21+9/Contents/Home"
sdk = tools / "android-sdk"
android = sdk / "platforms/android-37.0/android.jar"
lib = sdk / "cmdline-tools/latest/lib/external/com"
libs = os.pathsep.join(str(next(lib.rglob(pattern))) for pattern in ("smali-dexlib2-*.jar", "guava-*.jar"))

def run(*command):
    subprocess.run(list(map(str, command)), check=True, env=dict(os.environ, JAVA_HOME=str(jdk)))

if hashlib.sha256(args.release_base.read_bytes()).hexdigest() not in {
    "d5e8a5ed0178494eb0747cc21f3c51bf43080098e0e59115d2314880e1827f7f",
    "23fbfc444dffadae6202e60f2a43b941cffa75fa79cb771c76cfdcc5c84f8cdd",
}:
    raise SystemExit("Expected the signed 0.1.67 or 1.0.0 release baseline")
with tempfile.TemporaryDirectory() as temp:
    work = Path(temp)
    classes, dex, mod = (work / name for name in ("classes", "dex", "mod"))
    for folder in (classes, dex, mod):
        folder.mkdir()
    with zipfile.ZipFile(args.release_base) as archive:
        for name in ("app/Shortcuts.apk", "app/Shortcuts.apk.idsig", "settings.json"):
            archive.extract(name, mod)
        with zipfile.ZipFile(io.BytesIO(archive.read("hooks.jar"))) as hooks:
            (work / "baseline.dex").write_bytes(hooks.read("classes.dex"))
    (mod / "mod.json").write_bytes((ROOT / "package/mod.json").read_bytes())
    placeholder = work / "CarPlayPlaceholder.java"
    image = base64.b64encode((ROOT / "assets/carplay-placeholder.jpg").read_bytes()).decode("ascii")
    placeholder.write_text('package dev.neev.ccnc_media; final class CarPlayPlaceholder { static final String DATA = "' + image + '"; }')
    source = ROOT / "src/dev/neev/ccnc_media/RouteBarView.java"
    run(jdk / "bin/javac", "-source", "8", "-target", "8", "-classpath", android,
        "-sourcepath", os.pathsep.join(map(str, [ROOT / "src", ROOT / "stubs"])),
        "-d", classes, placeholder, source.parent / "BoundedEventStore.java", ROOT / "tests/LogMigrationTest.java", ROOT / "tests/LayoutTest.java", ROOT / "tests/RouteClockTest.java", ROOT / "tests/RouteProgressTest.java",
        *[source.parent / (name + ".java") for name in ['RouteBarView', 'RouteClock', 'RouteFeed', 'RouteProgress', 'ArrivalInfoReader', 'AppSlot', 'AppSlotSheet', 'AppSlotSplitPicker', 'WarmerSwipe', 'VolumePanelHook', 'BottomBarSurface', 'BottomMediaView']])
    run(jdk / "bin/java", "-cp", classes, "dev.neev.ccnc_media.LayoutTest")
    run(jdk / "bin/java", "-cp", classes, "dev.neev.ccnc_media.LogMigrationTest")
    for test in ("RouteClockTest", "RouteProgressTest"):
        run(jdk / "bin/java", "-cp", classes, "dev.neev.ccnc_media." + test)
    route_classes = sorted(p for p in (classes / "dev/neev/ccnc_media").glob("*.class") if p.stem.split("$")[0] in ['BoundedEventStore', 'RouteBarView', 'RouteClock', 'RouteFeed', 'RouteProgress', 'ArrivalInfoReader', 'AppSlot', 'AppSlotSheet', 'AppSlotSplitPicker', 'WarmerSwipe', 'VolumePanelHook', 'BottomBarSurface', 'BottomMediaView'])
    run(sdk / "build-tools/36.0.0/d8", "--min-api", "19", "--lib", android,
        "--classpath", classes, "--output", dex, *route_classes)
    run(jdk / "bin/javac", "-cp", libs, "-d", classes, ROOT / "tools/Merge.java")
    run(jdk / "bin/java", "-cp", str(classes) + os.pathsep + libs, "Merge",
        work / "baseline.dex", dex / "classes.dex", work / "merged.dex")
    with zipfile.ZipFile(mod / "hooks.jar", "w", zipfile.ZIP_DEFLATED) as hooks:
        hooks.write(work / "merged.dex", "classes.dex")
    run(jdk / "bin/java", "-cp", args.workspace / "simulation_source/build/signclasses",
        "hmgapi.engine.Signing", "sign", mod, args.key)
    output = ROOT / "dist/ccnc-theme-for-5w-mod.zip"
    output.parent.mkdir(exist_ok=True)
    with zipfile.ZipFile(output, "w", zipfile.ZIP_DEFLATED) as archive:
        for file in sorted(mod.rglob("*")):
            if file.is_file():
                archive.write(file, file.relative_to(mod))
    print(output)
