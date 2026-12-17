# ccNC / Pleos 스타일 빌드 (1.0.7)

차량에 설치된 서명된 1.0.5 모듈(SHA-256 고정)을 기준으로 만듭니다.

- 스타일 값은 분할화면 커스텀 설정의 `ui-style`(`ccnc`/`pleos`)을 씁니다. 테마는
  `content://kr.blackr.customsplit.config`의 `voice_skin` 호출이 돌려주는 `style`을
  2초 캐시로 읽습니다(`UiStyle`). 분할화면 모드가 없으면 ccNC로 동작합니다.
- 모서리: ccNC 10px, Pleos 창·패널·버튼 24px / 작은 요소 14px.
  음량창, 지도 지점 버튼, 길안내 목록 버튼의 상수를 `UiStyle` 호출로 바꿉니다.
  경로 막대(경로 취소·남은 거리·목적지 캡슐)는 두 스타일 모두 원래 44px 캡슐 그대로입니다.
- 같은 호출의 `mode`(`auto`/`black`/`white`)로 화면 모드를 고정합니다. 설치본의
  `Configuration.uiMode`를 읽는 9곳마다 `UiStyle.uiMode(int)`를 거치게 해서, 블랙·화이트면
  차량 주야간과 상관없이 테마 요소가 고정됩니다(순정 지도 색은 바뀌지 않음).
  하단 미디어 바는 주야간 전환이나 내비 재시작 때 다시 읽습니다.
- 앱 서랍(`AppSlotSheet`)을 교체합니다. ccNC는 기존 5열 시트, Pleos는 반투명 유리
  패널·안내 문구·구분선·5×2 아이콘 격자(한 페이지 10개)·페이지 점입니다. 앱을 길게 누르면 편집 모드가
  되고, 끌어서 순서를 바꾸고(가장자리에 대고 있으면 페이지 이동) '완료'로 끝냅니다. 순서는
  `Settings.System` `neev_app_order`(분할화면 쪽 system 프로세스가 씀)와 프로세스별
  `ccnc_app_drawer` 설정에 키 목록으로 저장됩니다.

`StylePatch.java`가 나머지 클래스가 그대로인지, 바뀐 메서드는 상수 자리만 호출로
바뀌었는지, 앱 서랍의 공개 메서드가 유지되는지 확인합니다. APK와 `settings.json`은
1.0.5 그대로입니다. 스타일을 바꾸면 2초 안에 반영됩니다.

```sh
python3 tools/style-release/build.py --base ccnc-theme-for-5w-1.0.5.zip \
  --key original-hmg-signing.key --output ccnc-theme-for-5w-1.0.7.zip
python3 tools/usb-release/package_usb.py ccnc-theme-for-5w-1.0.7.zip ccnc-theme-for-5w-1.0.7-usb.zip
```

## 1.0.7 추가: 테마 설정 앱 1.0.3

- `ThemeSettings.apk`를 다시 빌드합니다(`ccnc-theme-for-5w/local/shortcuts.keystore`, 1.0.5와 같은 인증서).
- 설정 앱에 "스타일(ccNC/Pleos)"·"화면 모드(자동/블랙/화이트)" 줄이 생깁니다.
  - 분할화면 모드가 있으면 값의 주인은 분할화면입니다. 설정 앱은 `call("set_ui", extras{style|mode})`로
    분할화면에 쓰고, 화면에는 `voice_skin` 값을 보여 줍니다.
  - 분할화면 모드가 없으면 설정 앱 자체(`options` 설정의 `ui-style`/`ui-mode`)에 두고, 테마의
    `UiStyle`이 `content://dev.neev.ccnc.settings` `call("ui")`로 읽습니다.
- Pleos 앱 서랍은 안내 문구·구분선 없이 격자만 나오고, 편집 중에는 페이지 점 오른쪽에 "완료"가 뜹니다.
  끌 때는 1.15배로 키운 앱이 손가락을 따라 움직입니다.

## Pleos 앱 아이콘

Pleos 스타일 앱 서랍에서 이 프로젝트의 앱들(테마 설정, 분할화면 커스텀, NEMESIS, HMG-API, 택시미터기,
e-ASD, 사운드 스테이지, 무선 ADB, Precondition; 2026-12-16 차에서 읽은 설치 앱 기준)은
`AppSlotSheet.PleosIcon`이 그린 아이콘(세로 그라데이션 + 흰 그림)을 씁니다. 그림은 코드로 직접
그렸고 순정 아이콘이나 외부 아이콘 세트에서 가져온 것이 없습니다. 그 밖의 앱은 원래 아이콘을 씁니다.
시뮬레이터(app-drawer-preview.js)는 같은 그림을 SVG로 그립니다.
