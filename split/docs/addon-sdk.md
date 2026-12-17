# 분할화면 위젯 SDK (프로토콜 v1)

다른 앱이 분할화면 오른쪽 패널에 자기 위젯 페이지를 띄우는 규격이다. 이 규격대로 만든 앱은 설치만 하면 분할화면이 알아서 찾아서 켠다. 호스트에 패키지 이름을 등록하거나 목록에 따로 추가할 필요가 없다.

- 호스트: 분할화면 앱 `kr.blackr.customsplit` (1.0.10부터 아래 내용 전부 적용)
- 공용 설정(분할화면 설정 화면): 스타일 `ui-style` = ccnc | pleos, 화면 모드 `ui-mode` = auto | black | white. 다른 모드와 테마는 `voice_skin` 호출로 읽는다.
- 대상: 국내 아이오닉 5 Gen5W, Android 4.4 (API 19), 화면 1920×720, density 160 (px = dp)
- SDK 소스: `sdk/src/kr/blackr/split/sdk/` (`WidgetProtocol`, `WidgetPalette`, `WidgetStyle`)
- 예제: `examples/clock/` (시계 예제)

## 1. 앱을 위젯으로 등록하기 (매니페스트만)

exported `Service` 하나에 인텐트 필터와 meta-data 세 개를 넣는다. 이것이 등록의 전부다.

```xml
<service android:name=".MyWidgetService" android:exported="true">
  <intent-filter><action android:name="kr.blackr.customsplit.action.WIDGET_PROVIDER"/></intent-filter>
  <meta-data android:name="kr.blackr.customsplit.widget.ID" android:value="my_widget"/>
  <meta-data android:name="kr.blackr.customsplit.widget.TITLE" android:value="내 위젯"/>
  <meta-data android:name="kr.blackr.customsplit.widget.VERSION" android:value="1"/>
  <!-- 선택: 패널 위에 TITLE을 제목으로 표시 -->
  <meta-data android:name="kr.blackr.customsplit.widget.SHOW_TITLE" android:value="true"/>
</service>
```

| meta-data | 규칙 |
|---|---|
| `ID` | 소문자로 시작, 영문 소문자·숫자·`_`·`.`·`-`, 80자 이하. 앱 안에서 고유. |
| `TITLE` | 설정 목록에 보이는 이름. 1~60자. |
| `VERSION` | 정수 `1`. 다르면 무시된다. |
| `SHOW_TITLE` | 선택. `true`면 패널 위에 제목을 띄운다. |

서비스에 `android:permission`을 걸지 않는다. 걸면 호스트가 그 권한이 없어 연결이 거부된다.

### 자동 인식 (호스트 1.0.10부터)

- 호스트는 패널을 그릴 때와 설정 화면을 열 때 설치된 앱을 훑는다. 같은 검사는 5초에 한 번까지만 한다.
- 처음 보는 위젯은 자동으로 켜고 위젯 순서 맨 뒤에 붙인다.
- 한 위젯은 한 번만 자동으로 켠다. 사용자가 설정에서 끄면 다시 켜지지 않는다.
- 1.0.10으로 올리기 전에 이미 설치돼 있던 위젯은 사용자가 고른 상태를 그대로 둔다.
- 앱을 지우면 목록에서 빠진다.
- 자동 켜기는 설정 키 `addon-auto-enable`(기본 켜짐)로 끌 수 있다. 아직 설정 화면에는 이 항목이 없다.

## 2. 통신 흐름 (Messenger)

1. 호스트가 위젯을 보여 줄 때 서비스를 명시적 컴포넌트로 바인딩하고 `SUBSCRIBE`를 보낸다. 이 메시지에는 `version`, 무작위 `instance` 토큰, `replyTo`, 아래 표시 값이 담긴다.
2. 제공자는 `FRAME`에 `RemoteViews`를 담아 보낸다. 같은 `version`과 `instance`를 돌려준다.
3. 보이지 않게 되거나 다른 위젯으로 넘어가면 호스트가 `UNSUBSCRIBE`를 보내고 바인딩을 푼다. 제공자는 타이머와 센서 등 자원을 정리한다.
4. 문제가 생기면 `FAILURE`로 짧은 문구를 보낼 수 있다.
5. 첫 응답이 3초 안에 없거나 연결이 끊기면 호스트가 세션을 닫고, 다시 시도한다.

| 상수 | 값 | 방향 |
|---|---|---|
| `SUBSCRIBE` | 1 | 호스트 → 제공자 |
| `UNSUBSCRIBE` | 2 | 호스트 → 제공자 |
| `FRAME` | 3 | 제공자 → 호스트 (`remote_views`) |
| `FAILURE` | 4 | 제공자 → 호스트 (`error`) |

호스트는 `RemoteViews`만 적용하며, 제공자 코드를 호스트 프로세스에 불러오지 않는다. 버튼 동작은 제공자가 만든 명시적 `PendingIntent`로 처리한다. 그 동작은 제공자 앱 권한으로 실행되므로, 사용자는 믿을 수 있는 앱만 설치해야 한다.

## 3. SUBSCRIBE에 담기는 값

모든 값은 선택이다. 없으면 이전 호스트로 보고 기본값을 쓴다.

| 키 | 형 | 내용 | 없을 때 |
|---|---|---|---|
| `theme` | String | `light` / `dark` (차량 주야간) | `dark` |
| `panel_color` | int ARGB | 패널 배경색. 사용자가 고른 팔레트이며, "ccNC 테마와 연동"을 고르면 테마 색이 들어간다. | theme 기본색 |
| `foreground_color`, `accent_color` | int ARGB | 글자, 강조 | 배경 밝기로 계산 |
| `button_color`, `button_foreground_color` | int ARGB | 버튼 배경(반투명 가능), 버튼 글자 | 배경 밝기로 계산 |
| `ui_style` | String | `ccnc` / `pleos` (1.0.10) | `ccnc` |
| `corner_radius` | int px | 창·카드·큰 버튼 모서리. ccNC 10, Pleos 24 (1.0.10) | 10 |
| `small_corner_radius` | int px | 아이콘 등 작은 요소. ccNC 10, Pleos 14 (1.0.10) | 10 |

주야간, 배경색, 스타일 중 하나라도 바뀌면 호스트가 구독을 새로 시작한다. 새 `SUBSCRIBE`가 올 때마다 아래처럼 다시 읽는다.

```java
WidgetPalette palette = WidgetPalette.fromSubscription(data);
WidgetStyle style = WidgetStyle.fromSubscription(data);
// palette.foreground / accent / buttonBackground / buttonForeground
// style.isPleos(), style.cornerRadius, style.smallCornerRadius
```

### 레이아웃 규칙

- 루트는 가로·세로 `match_parent`이고 배경은 투명하게 둔다. 패널 배경과 바깥 모서리는 호스트가 그린다.
- 위젯 안의 카드나 버튼 모서리는 `style.cornerRadius`에 맞춘다. 그래야 ccNC/Pleos를 바꿀 때 다른 창들과 같이 바뀐다.
- 글자와 버튼 색은 호스트가 강제로 바꾸지 않는다. 직접 정하려면 `WidgetPalette.fixed(...)`를 쓴다. 이때도 밝은 배경과 어두운 배경 모두에서 읽히는지 확인한다.

## 4. 호스트에 요청하기 (ContentResolver.call)

대상은 `WidgetProtocol.CONFIG_URI` = `content://kr.blackr.customsplit.config`이다. 호스트가 없거나 요청을 거절하는 경우를 항상 처리하고, UI 스레드에서는 부르지 않는다.

| 메서드 | 누가 | 결과 |
|---|---|---|
| `request_close` (`CALL_REQUEST_CLOSE`) | 사용자가 켠 제공자나 시스템만 | 분할 패널을 닫아 달라고 요청한다. 전체 화면 앱을 열기 전에 쓴다. 닫힘을 보장하지는 않는다. |
| `voice_skin` (`CALL_STYLE`) | 누구나 | `style` = `ccnc` / `pleos`, `mode` = `black` / `white` / `auto`(차량 주야간 따름). `WidgetStyle.query(context)`가 이 호출을 감싼다. ccNC 테마 1.0.7도 이 호출로 스타일을 맞춘다. 이름을 바꾸거나 호출자를 제한하지 않는다. |

## 5. 공용 아이콘

카플레이와 안드로이드 오토 아이콘은 호스트 APK에 이미지가 하나씩만 있다. 하단 미디어바와 알림 배너가 같은 이미지를 쓴다. 위젯도 자기 사본을 넣지 말고 이 이미지를 빌려 쓴다.

```java
Drawable cp = WidgetStyle.sharedIcon(context, WidgetProtocol.SHARED_ICON_CARPLAY, palette.foreground);
Drawable aa = WidgetStyle.sharedIcon(context, WidgetProtocol.SHARED_ICON_ANDROID_AUTO, palette.foreground);
```

호스트가 없으면 `null`이 돌아온다. `RemoteViews`에는 Drawable을 직접 넣을 수 없으므로, 비트맵으로 그려서 `setImageViewBitmap`으로 넘긴다.

## 6. 예제 (`examples/clock`)

- 매니페스트: 1장의 등록 내용 그대로다.
- `ClockWidgetService`: 1초마다 시각을 보낸다. 팔레트의 전경색과 강조색을 쓰고, 받은 스타일과 모서리 값을 아래 줄에 표시한다. 누르면 숫자가 올라간다.
- 시뮬레이터: 분할화면 "위젯 구성" 카드의 [SDK 예제 앱 설치]를 누르면 이 예제가 자동으로 켜져 맨 뒤에 붙는다. 스타일을 바꾸면 표시되는 모서리 값도 바뀐다.

## 7. 확인 상태

- 실차에서 확인함 (2026-11-25): 발견, 단일 세션 표시, 앱 열기 버튼으로 패널을 접고 전체 화면 앱으로 이동. 서로 다른 서명의 APK 두 개(시계 예제, 택시미터기)로 확인했다.
- PC에서 빌드·검증만 함 (1.0.10, 실차 미확인): 자동 인식과 자동 켜기, `ui_style`·`corner_radius`·`small_corner_radius` 전달, `WidgetStyle`, 공용 아이콘.
- 남은 검증: 악성 제공자, 여러 애드온 동시 사용, 장시간 작동. Android 4.4의 Messenger는 보낸 쪽 UID를 메시지마다 확인하기 어렵다. 그래서 토큰과 패키지 검사만으로 완전한 인증이라고 보지 않는다.
- e-ASD 등 다른 앱은 이 규격을 각자 구현해야 자동으로 인식된다.
