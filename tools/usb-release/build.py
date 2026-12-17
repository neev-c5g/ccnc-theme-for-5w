#!/usr/bin/env python3
"""Build a narrow USB-log fix from the verified 1.0.2 vehicle backup.

The installed backup is an input, not a complete source build. No APK or
settings payload is regenerated; only the DEX and module version are changed.
"""
import argparse
import hashlib
import json
import os
import shutil
import subprocess
import tempfile
import zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
PROJECT = HERE.parents[1]
WORKSPACE = PROJECT.parent
TOOLS = WORKSPACE / '.tools'
JDK = TOOLS / 'java-build/jdk-17.0.21+9/Contents/Home'
SDK = TOOLS / 'android-sdk'
DEXLIB = SDK / 'cmdline-tools/latest/lib/external/com/android/tools/smali/smali-dexlib2/3.0.9/smali-dexlib2-3.0.9.jar'
GUAVA = SDK / 'cmdline-tools/latest/lib/external/com/google/guava/guava/33.4.0-jre/guava-33.4.0-jre.jar'
SIGNING = WORKSPACE / 'simulation_source/build/signclasses'
UUID = '76d2e643-31bb-8b68-84f2-fe5dcf478a1b'
BASE_HASH = '9cfebe560eaa1a82d3983788ae88ec9a7e602fdb7c177b456b562816ac64606f'

def run(*args, **kw):
    subprocess.run([str(x) for x in args], check=True, **kw)

def verify(path):
    output = subprocess.check_output([str(JDK/'bin/java'), '-cp', str(SIGNING),
                                      'hmgapi.engine.Signing', 'verify', str(path)], text=True)
    if UUID not in output:
        raise SystemExit('Incorrect module signer')
    print(output.strip())

def main():
    global JDK, SDK, DEXLIB, GUAVA, SIGNING
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument('--base-dir', type=Path, required=True, help='Verified 1.0.2 module backup directory')
    ap.add_argument('--key', type=Path, required=True, help='Original HMG-API signing key')
    ap.add_argument('--version', required=True, help='Release version newer than 1.0.2')
    ap.add_argument('--output', type=Path, required=True)
    ap.add_argument('--workspace', type=Path, default=WORKSPACE, help='Directory containing .tools and simulation_source')
    args = ap.parse_args()
    tools=args.workspace/'.tools'
    JDK=tools/'java-build/jdk-17.0.21+9/Contents/Home'
    SDK=tools/'android-sdk'
    DEXLIB=SDK/'cmdline-tools/latest/lib/external/com/android/tools/smali/smali-dexlib2/3.0.9/smali-dexlib2-3.0.9.jar'
    GUAVA=SDK/'cmdline-tools/latest/lib/external/com/google/guava/guava/33.4.0-jre/guava-33.4.0-jre.jar'
    SIGNING=args.workspace/'simulation_source/build/signclasses'
    if not args.version or any(not p.isdigit() for p in args.version.split('.')) or tuple(map(int,args.version.split('.'))) <= (1,0,2):
        ap.error('version must be a numeric version newer than 1.0.2')
    if args.output.exists():
        ap.error('output already exists')
    base=args.base_dir.resolve()
    verify(base)
    if hashlib.sha256((base/'hooks.jar').read_bytes()).hexdigest() != BASE_HASH:
        raise SystemExit('Unrecognized baseline hooks.jar; refusing to patch')
    meta=json.loads((base/'mod.json').read_text())
    if meta.get('id') != 'blackr-ccnc-theme-for-5w' or meta.get('version') != '1.0.2':
        raise SystemExit('Unexpected baseline identity or version')
    with tempfile.TemporaryDirectory(prefix='ccnc-usb-release-') as tmp:
        temp=Path(tmp); mod=temp/'mod'; shutil.copytree(base,mod)
        shutil.rmtree(mod/'META-HMGAPI')
        with zipfile.ZipFile(base/'hooks.jar') as jar:
            original=temp/'original.dex'; original.write_bytes(jar.read('classes.dex'))
        classes=temp/'classes'; classes.mkdir()
        dex=temp/'dex'; dex.mkdir()
        env=dict(os.environ,JAVA_HOME=str(JDK))
        run(JDK/'bin/javac','-source','8','-target','8','-d',classes,PROJECT/'src/dev/neev/ccnc_media/BoundedEventStore.java',PROJECT/'tests/LogMigrationTest.java')
        run(JDK/'bin/java','-cp',classes,'dev.neev.ccnc_media.LogMigrationTest')
        hmg=args.workspace/'analysis/hmgapi-v1.0.2-official/source/HMG-API-1.0.2/core/runtime/java'
        android=SDK/'platforms/android-37.0/android.jar'
        run(JDK/'bin/javac','--release','8','-cp',android,'-sourcepath',hmg,'-d',classes,
            PROJECT/'src/dev/neev/ccnc_media/CameraVisibilityPolicy.java',
            PROJECT/'src/dev/neev/ccnc_media/CameraVisibilityObserver.java')
        camera=sorted((classes/'dev/neev/ccnc_media').glob('CameraVisibility*.class'))
        run(SDK/'build-tools/36.0.0/d8','--min-api','19','--lib',android,'--classpath',classes,
            '--output',dex,classes/'dev/neev/ccnc_media/BoundedEventStore.class',
            classes/'dev/neev/ccnc_media/BoundedEventStore$Event.class',*camera,env=env)
        cp=os.pathsep.join(map(str,(DEXLIB,GUAVA)))
        run(JDK/'bin/javac','-cp',cp,'-d',temp,HERE/'Merge.java',HERE/'tests/UsbLogExportDexTest.java')
        cp=os.pathsep.join((str(temp),cp)); merged=temp/'merged.dex'
        run(JDK/'bin/java','-cp',cp,'Merge',original,dex/'classes.dex',merged)
        run(JDK/'bin/java','-cp',cp,'UsbLogExportDexTest',original,merged)
        with zipfile.ZipFile(mod/'hooks.jar','w',zipfile.ZIP_DEFLATED) as jar:
            jar.write(merged,'classes.dex')
        meta['version']=args.version
        (mod/'mod.json').write_text(json.dumps(meta,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
        run(JDK/'bin/java','-cp',SIGNING,'hmgapi.engine.Signing','sign',mod,args.key)
        verify(mod)
        args.output.parent.mkdir(parents=True,exist_ok=True)
        with zipfile.ZipFile(args.output,'x',zipfile.ZIP_DEFLATED) as out:
            for item in sorted(mod.rglob('*')):
                if item.is_file():out.write(item,item.relative_to(mod).as_posix())
    print('Signed module:',args.output)

if __name__=='__main__':main()
