#!/usr/bin/env python3
"""Unify the theme's panel corners on the signed 1.0.5 vehicle release.

Only four float literals in hooks.jar change (see CornerPatch.java); APKs,
settings and every other DEX class are copied as they are.
"""
import argparse, hashlib, json, os, shutil, subprocess, tempfile, zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
UUID = '76d2e643-31bb-8b68-84f2-fe5dcf478a1b'
BASE_HASH = 'ad8cdacca56c133b36ce8c61845d9218e238ad71115ed4f2bd8f854ae9175aeb'  # ccnc-theme-for-5w-1.0.5.zip

def run(*a, **kw): subprocess.run([str(x) for x in a], check=True, **kw)

def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument('--base', type=Path, required=True, help='Signed ccnc-theme-for-5w-1.0.5.zip')
    ap.add_argument('--key', type=Path, required=True, help='Original HMG-API signing key')
    ap.add_argument('--version', default='1.0.6')
    ap.add_argument('--output', type=Path, required=True)
    ap.add_argument('--workspace', type=Path, default=HERE.parents[2])
    args = ap.parse_args()
    tools = args.workspace / '.tools'
    jdk = tools / 'java-build/jdk-17.0.21+9/Contents/Home/bin'
    ext = tools / 'android-sdk/cmdline-tools/latest/lib/external/com'
    cp = os.pathsep.join(map(str, (ext / 'android/tools/smali/smali-dexlib2/3.0.9/smali-dexlib2-3.0.9.jar',
                                   ext / 'google/guava/guava/33.4.0-jre/guava-33.4.0-jre.jar')))
    signing = args.workspace / 'simulation_source/build/signclasses'
    if args.output.exists(): ap.error('output already exists')
    if hashlib.sha256(args.base.read_bytes()).hexdigest() != BASE_HASH:
        raise SystemExit('Unrecognized 1.0.5 base; refusing to patch')
    def verify(path):
        out = subprocess.check_output([str(jdk / 'java'), '-cp', str(signing), 'hmgapi.engine.Signing', 'verify', str(path)], text=True)
        if UUID not in out: raise SystemExit('Incorrect module signer')
        print(out.strip())
    with tempfile.TemporaryDirectory(prefix='ccnc-corner-') as tmp:
        tmp = Path(tmp); mod = tmp / 'mod'
        with zipfile.ZipFile(args.base) as z: z.extractall(mod)
        verify(mod)
        meta = json.loads((mod / 'mod.json').read_text())
        if meta.get('id') != 'blackr-ccnc-theme-for-5w' or meta.get('version') != '1.0.5':
            raise SystemExit('Unexpected base identity or version')
        shutil.rmtree(mod / 'META-HMGAPI')
        with zipfile.ZipFile(mod / 'hooks.jar') as jar: (tmp / 'original.dex').write_bytes(jar.read('classes.dex'))
        (tmp / 'classes').mkdir()
        run(jdk / 'javac', '-cp', cp, '-d', tmp / 'classes', HERE / 'CornerPatch.java')
        run(jdk / 'java', '-cp', os.pathsep.join((str(tmp / 'classes'), cp)), 'CornerPatch', tmp / 'original.dex', tmp / 'patched.dex')
        with zipfile.ZipFile(mod / 'hooks.jar', 'w', zipfile.ZIP_DEFLATED) as jar: jar.write(tmp / 'patched.dex', 'classes.dex')
        meta['version'] = args.version
        (mod / 'mod.json').write_text(json.dumps(meta, ensure_ascii=False, indent=2) + '\n', encoding='utf8')
        run(jdk / 'java', '-cp', signing, 'hmgapi.engine.Signing', 'sign', mod, args.key)
        verify(mod)
        args.output.parent.mkdir(parents=True, exist_ok=True)
        with zipfile.ZipFile(args.output, 'x', zipfile.ZIP_DEFLATED) as out:
            for item in sorted(mod.rglob('*')):
                if item.is_file(): out.write(item, item.relative_to(mod).as_posix())
    print('Signed module:', args.output)

if __name__ == '__main__': main()
