# 창 모서리 통일 빌드 (1.0.6)

차량에 설치된 서명된 1.0.5 모듈(`ccnc-theme-for-5w-1.0.5.zip`, SHA-256 고정)을
기준으로 테마가 직접 그리는 창의 모서리 반지름을 10px로 통일합니다. 기준은 지도를
옮겼을 때 하단에 나오는 지점 버튼(`RouteBarView$PointKey`, 이미 10px)입니다.

| 위치 | 이전 | 이후 |
| --- | --- | --- |
| 음량창 위쪽 모서리 (`VolumePanelHook$Panel`) | 20×h/85 (85px 높이에서 20px) | 10×h/85 (10px) |
| 앱 선택 시트 (`AppSlotSheet`) | 20px | 10px |
| 길안내 목록 버튼 (`GuideOverlay`) | 8px | 10px |
| 경로 막대 (`RouteBarView`) | 44px | 10px |

`hooks.jar` 안의 상수 네 개만 바뀝니다. `CornerPatch.java`가 나머지 427개 클래스가
그대로인지, 바뀐 클래스는 위 상수 외에 달라진 것이 없는지 확인합니다. APK와
`settings.json`은 1.0.5 그대로입니다. 통합검색 버튼(19px)은 옆의 순정 버튼과 맞춘
값이라 그대로 두었고, 원형 버튼과 아이콘 내부 도형은 모서리가 아니라서 제외했습니다.

```sh
python3 tools/corner-release/build.py \
  --base /path/to/ccnc-theme-for-5w-1.0.5.zip \
  --key /path/to/original-hmg-signing.key \
  --output /path/to/ccnc-theme-for-5w-1.0.6.zip
python3 tools/usb-release/package_usb.py \
  /path/to/ccnc-theme-for-5w-1.0.6.zip /path/to/ccnc-theme-for-5w-1.0.6-usb.zip
```

PC 검증은 DEX 차이와 서명 확인까지입니다. 실차 표시는 따로 확인해야 합니다.
