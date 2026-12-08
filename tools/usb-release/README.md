# USB 로그 자동 내보내기 제거 빌드

이 빌드는 차량에서 백업한 ccNC Theme for 5W 1.0.2 모듈을 기준으로 합니다.
기준 `hooks.jar`의 SHA-256과 모듈 서명을 확인한 뒤 진단 로그의 USB 복사를
중지하고 새로 생성하는 테마 식별자를 `neev`로 변경합니다. 과거 진단 로그를
이관하기 위해 기존 디렉터리 이름은 읽기용으로만 참조합니다. 차량 내부의
진단 로그 자체는 유지됩니다.

이 디렉터리는 전체 1.0.2 소스가 아니며, 빌드에는 확인된 차량 백업의 모듈
디렉터리와 원래의 HMG-API 서명 키가 별도로 필요합니다. APK 및 사용자 설정
파일은 백업 그대로 보존합니다. `build.py`는 기존 출력 파일을 덮어쓰지 않습니다.

```sh
python3 tools/usb-release/build.py \
  --workspace /path/to/HD_NV \
  --base-dir /path/to/verified-1.0.2-module \
  --key /path/to/original-hmg-signing.key \
  --version 1.0.3 \
  --output /path/to/ccnc-theme-for-5w-1.0.3.zip
python3 tools/usb-release/package_usb.py \
  /path/to/ccnc-theme-for-5w-1.0.3.zip \
  /path/to/ccnc-theme-for-5w-1.0.3-usb.zip
```

차량 기기에서 업데이트와 USB 재연결을 실제 검증하기 전에는 로컬 DEX 및
서명 검사 결과를 차량 동작 확인으로 간주하면 안 됩니다.
