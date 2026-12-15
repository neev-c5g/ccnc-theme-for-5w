# 진단 로그 끄기 빌드

이 빌드는 차량에서 백업한 ccNC Theme for 5W 1.0.2 모듈을 기준으로 합니다.
기준 `hooks.jar`의 SHA-256과 모듈 서명을 확인한 뒤 진단 로그의 USB 복사를
중지하고 새로 생성하는 테마 식별자를 `neev`로 변경합니다. 1.0.4부터는 차량 내부
진단 로그도 만들지 않습니다(로그 저장소가 열리지 않으며 기존 파일은 건드리지 않음).
1.0.5부터는 후방카메라 감시 클래스(`CameraVisibility*`)도 교체해 logcat 경고를 없앱니다.
이 클래스를 컴파일하려면 `--workspace` 아래에 HMG-API 1.0.2 런타임 소스가 필요합니다.

이 디렉터리는 전체 1.0.2 소스가 아니며, 빌드에는 확인된 차량 백업의 모듈
디렉터리와 원래의 HMG-API 서명 키가 별도로 필요합니다. APK 및 사용자 설정
파일은 백업 그대로 보존합니다. `build.py`는 기존 출력 파일을 덮어쓰지 않습니다.

```sh
python3 tools/usb-release/build.py \
  --workspace /path/to/HD_NV \
  --base-dir /path/to/verified-1.0.2-module \
  --key /path/to/original-hmg-signing.key \
  --version 1.0.5 \
  --output /path/to/ccnc-theme-for-5w-1.0.5.zip
python3 tools/usb-release/package_usb.py \
  /path/to/ccnc-theme-for-5w-1.0.5.zip \
  /path/to/ccnc-theme-for-5w-1.0.5-usb.zip
```

차량 기기에서 업데이트와 USB 재연결을 실제 검증하기 전에는 로컬 DEX 및
서명 검사 결과를 차량 동작 확인으로 간주하면 안 됩니다.
