#!/usr/bin/env python3
"""Wrap a signed ccNC module in the HMG-API USB update layout."""
import argparse
import json
import zipfile
from pathlib import Path

parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('module',type=Path)
parser.add_argument('output',type=Path)
args=parser.parse_args()
with zipfile.ZipFile(args.module) as source:
    if source.testzip() is not None: raise SystemExit('Invalid module ZIP')
    meta=json.loads(source.read('mod.json'))
if meta.get('id')!='blackr-ccnc-theme-for-5w': raise SystemExit('Incorrect module')
version=meta.get('version','')
if not version or any(not part.isdigit() for part in version.split('.')): raise SystemExit('Invalid version')
if args.output.exists(): raise SystemExit('Output already exists')
name='ccnc-theme-for-5w-'+version+'.zip'
readme='''ccNC Theme for 5W 설치

1. 이 압축파일을 풀고 HMGAPI 폴더를 USB 최상위에 복사합니다.
2. 차량의 HMG-API에서 USB 업데이트를 확인하고 패키지를 설치합니다.
3. 필요한 경우 내비게이션을 재시작합니다.

HMG-API가 미리 설치되어 있어야 합니다.
아이오닉 5 (NE) 2023–2024 외의 차량은 검증되지 않았습니다.
'''
args.output.parent.mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile(args.output,'x',zipfile.ZIP_DEFLATED) as usb:
    usb.write(args.module,'HMGAPI/updates/'+name)
    usb.writestr('설치안내.txt',readme)
with zipfile.ZipFile(args.output) as usb:
    if usb.testzip() is not None or usb.read('HMGAPI/updates/'+name)!=args.module.read_bytes():
        raise SystemExit('USB package verification failed')
print('USB package:',args.output)
