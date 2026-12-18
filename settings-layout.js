// Split settings app as on the car from 1.2.1: title, tabs and the on/off switch in one row,
// five tabs (화면 / 스타일 / 알림 · 전화 / 위젯 / 공조바), one setting per line.
(function init(tries) {
  'use strict';
  const dialog = document.querySelector('dialog.vehicle-settings');
  const tabList = dialog?.querySelector('.settings-tabs');
  const form = dialog?.querySelector('#split-controls');
  const deck = dialog?.querySelector('.control-deck');
  const heading = dialog?.querySelector('.settings-heading');
  const source = text => [...document.querySelectorAll('.test-toolbar label')]
    .find(label => label.textContent.trim().startsWith(text))?.querySelector('select');
  const sources = { split: source('분할 위젯 스타일'), notice: source('알림 스타일'), drawer: source('앱서랍 스타일'), voice: source('음성인식 스타일'), mode: source('화면 모드') };
  const ready = dialog && tabList && form && deck && heading && tabList.querySelector('#tab-climate') && Object.values(sources).every(Boolean);
  if (!ready) { if (tries < 60) setTimeout(() => init(tries + 1), 100); return; }
  if (dialog.dataset.layout) return;
  dialog.dataset.layout = '5tabs';

  // header: title · tabs · switch · close
  const close = [...heading.querySelectorAll('button')].pop();
  heading.querySelector('h2').after(tabList);
  // The real switch stays in the form (other scripts read it there); the header shows a linked copy.
  const master = form.querySelector('.master-switch');
  const real = master?.querySelector('input');
  if (real) {
    master.hidden = true;
    const copy = document.createElement('label');
    copy.className = 'master-switch sl-only';
    const box = document.createElement('input');
    box.type = 'checkbox'; box.setAttribute('role', 'switch'); box.checked = real.checked;
    box.onchange = () => { if (real.checked !== box.checked) real.click(); };
    real.addEventListener('change', () => { box.checked = real.checked; });
    copy.append('사용', box);
    heading.insertBefore(copy, close);
  }

  const row = (label, control) => { const l = document.createElement('label'); l.className = 'option-row'; l.append(label, control); return l; };
  const proxy = (label, from) => {
    const select = document.createElement('select');
    select.innerHTML = from.innerHTML; select.value = from.value;
    select.onchange = () => { from.value = select.value; from.dispatchEvent(new Event('change', { bubbles: true })); };
    from.addEventListener('change', () => { select.value = from.value; });
    return row(label, select);
  };
  const section = (id, title) => {
    const s = document.createElement('section');
    s.id = id; s.className = 'control-card sl-only'; s.hidden = true; s.setAttribute('role', 'tabpanel');
    const h = document.createElement('h3'); h.textContent = title; s.append(h);
    return s;
  };
  const sub = text => { const h = document.createElement('h3'); h.textContent = text; return h; };

  const style = section('settings-style', '스타일');
  style.append(proxy('분할 위젯 스타일', sources.split), proxy('알림 스타일', sources.notice), proxy('앱 서랍 스타일', sources.drawer), proxy('음성인식 스타일', sources.voice));
  style.append(sub('화면 모드와 배경색'), proxy('화면 모드', sources.mode));
  const palette = form.querySelector('fieldset.palette-options');
  if (palette) {
    for (const control of palette.querySelectorAll('input,select')) control.setAttribute('form', 'split-controls');
    style.append(palette);
    // Pleos has its own white / black panel: the background colours only apply to the ccNC style.
    const hint = document.createElement('p');
    hint.textContent = 'Pleos 스타일은 자체 배경색(화이트 / 블랙)을 씁니다. 배경색은 ccNC 스타일에서만 적용됩니다.';
    palette.after(hint);
    const legend = palette.querySelector('legend');
    if (legend) legend.textContent = '분할 위젯 배경색 (ccNC 스타일)';
    const sync = () => { const pleos = sources.split.value === 'pleos'; palette.disabled = pleos; palette.style.opacity = pleos ? '.45' : ''; hint.hidden = !pleos; };
    sources.split.addEventListener('change', sync); sync();
  }

  const notice = section('settings-notice', '순정 알림 팝업');
  const note = document.createElement('p');
  note.textContent = '테마 배너를 고르면 순정 팝업 대신 화면 오른쪽 위에 배너 카드로 보여 줍니다. 분할 위젯이 접혀 있어도 뜹니다. 시뮬레이터에서는 아래 "알림 배너" 버튼으로 모양을 볼 수 있고, 이 탭의 선택은 표시만 됩니다.';
  notice.append(note);
  const choice = (label, off, on, chosen = 1) => {
    const select = document.createElement('select');
    select.innerHTML = `<option>${off}</option><option>${on}</option>`; select.selectedIndex = chosen;
    return row(label, select);
  };
  // 알림마다 "보기": 그 알림을 띄워 오른쪽 미리보기에 같이 보여 줌
  const noticeButton = text => [...document.querySelectorAll('.test-toolbar .control-group[aria-label="알림 배너"] button')].find(b => b.textContent === text);
  const withView = (rowEl, text) => {
    const from = noticeButton(text);
    if (!from) return rowEl;
    const view = document.createElement('button');
    view.type = 'button'; view.className = 'sl-view'; view.textContent = '보기';
    view.onclick = e => {
      e.preventDefault();
      window.simPreviewNotice = true; from.click();
      for (const ms of [60, 400, 5200, 7000]) setTimeout(() => window.simPreviewRefresh && window.simPreviewRefresh(), ms);
    };
    rowEl.append(view);
    return rowEl;
  };
  for (const [name, text] of [['카플레이 알림', '카플레이 연결'], ['지능형 공기 순환 알림', '지능형 공기 순환'], ['운전자 위치 기억 알림', '운전 위치 기억'], ['빌트인 캠 알림', ''], ['음성인식 안내 알림', 'Siri 안내'], ['블루투스 연결·해제 알림', '블루투스 연결'], ['전화 안내 알림', '통화 목록 안내']])
    notice.append(withView(choice(name, '순정', '테마 배너'), text));
  notice.append(sub('카플레이 · 전화'),
    choice('카플레이 연결 시 화면', '그대로 두기', '카플레이로 이동', 0),
    choice('카플레이 · 안드로이드 오토 화면에서 분할 위젯 사용', '끄기', '사용'),
    withView(choice('전화 수신', '분할 화면 전체', '위쪽 배너 (받기·끊기)'), '전화 수신'),
    choice('카플레이 음소거 시 일시정지', '끄기', '켜기'));
  form.after(style, notice);

  // tabs
  const mine = [['style', '스타일', style], ['notice', '알림 · 카플레이', notice]];
  const stock = [...tabList.querySelectorAll('button')];
  const display = tabList.querySelector('#tab-display');
  tabList.querySelector('#tab-climate').textContent = '공조바';
  let after = display;
  for (const [id, label, panel] of mine) {
    const tab = document.createElement('button');
    tab.type = 'button'; tab.id = 'tab-' + id; tab.textContent = label; tab.className = 'sl-only';
    tab.setAttribute('role', 'tab'); tab.setAttribute('aria-controls', panel.id); tab.setAttribute('aria-selected', 'false');
    panel.setAttribute('aria-labelledby', tab.id);
    tab.onclick = () => {
      for (const other of stock) {
        other.setAttribute('aria-selected', 'false');
        const p = dialog.querySelector('#' + other.getAttribute('aria-controls')); if (p) p.hidden = true;
      }
      for (const [otherId, , otherPanel] of mine) {
        const active = otherId === id;
        tabList.querySelector('#tab-' + otherId).setAttribute('aria-selected', String(active));
        otherPanel.hidden = !active;
      }
      dialog.querySelector('.settings-body').scrollTop = 0;
      previewMode(id === 'notice' ? 'widget' : '', id === 'notice');
    };
    after.after(tab); after = tab;
  }
  const previewMode = (only, noticeOn) => { window.simPreviewOnly = only; window.simPreviewNotice = Boolean(noticeOn); setTimeout(() => window.simPreviewRefresh && window.simPreviewRefresh(), 0); };
  const tabModes = { display: '', widgets: 'widget', climate: 'rail' };
  for (const tab of stock) tab.addEventListener('click', () => previewMode(tabModes[tab.id.replace('tab-', '')] || ''));
  dialog.addEventListener('close', () => previewMode(''));
  for (const tab of stock) tab.addEventListener('click', () => {
    for (const [id, , panel] of mine) { panel.hidden = true; tabList.querySelector('#tab-' + id).setAttribute('aria-selected', 'false'); }
  }, true);

  // One settings app (2026-12-17): the ccNC theme settings are the "하단바" tab here; the separate app is gone.
  const barPanel = dialog.querySelector('#settings-buttons');
  const barPreview = dialog.querySelector('.theme-bar-preview');
  const splitPreview = dialog.querySelector('.settings-preview');
  const volumeButton = [...heading.querySelectorAll('button')].find(b => b.textContent.includes('볼륨창'));
  if (barPanel && barPreview) {
    const legend = barPanel.querySelector('fieldset.palette-options legend');
    if (legend) legend.textContent = '하단바 배경색';
    // 하단 중앙 스와이프(차: 테마 설정의 "하단 중앙 스와이프", 값 none/apps/favorite/control/warm, 기본 열선·통풍)
    const swipeKey = 'ccnc-simulator-center-swipe';
    const swipeSelect = document.createElement('select');
    swipeSelect.id = 'centerSwipe';
    swipeSelect.innerHTML = '<option value="none">사용 안 함</option><option value="apps">Apps</option><option value="favorite">특정 앱</option><option value="control">미디어 재생·일시정지</option><option value="warm">열선 / 통풍</option>';
    try { swipeSelect.value = localStorage.getItem(swipeKey) || 'apps'; } catch { swipeSelect.value = 'apps'; }
    if (!swipeSelect.value) swipeSelect.value = 'apps';
    const swipeNames = { none: '사용 안 함', apps: 'Apps', favorite: '특정 앱', control: '미디어 재생·일시정지', warm: '열선 / 통풍' };
    const swipeLabel = () => { const b = document.querySelector('#swipeUp'); if (b) b.textContent = '▲ 아래에서 위로 밀기 · ' + swipeNames[swipeSelect.value]; };
    swipeSelect.onchange = () => { try { localStorage.setItem(swipeKey, swipeSelect.value); } catch {} swipeLabel(); };
    window.simSwipeAction = () => {
      const mode = swipeSelect.value;
      const layer = document.querySelector('#warmerLayer');
      if (mode === 'warm') { setWarmer(layer ? layer.hidden : true); return; }
      if (layer && !layer.hidden) setWarmer(false);
      if (mode === 'apps') showPanel('Apps');
      else if (mode === 'favorite') showPanel('택시미터기');
      else if (mode === 'control' && typeof toggleMediaPlayback === 'function') toggleMediaPlayback();
    };
    const swipeRow = row('하단 중앙 스와이프', swipeSelect);
    const summary = barPanel.querySelector('summary');
    if (summary) summary.after(swipeRow); else barPanel.prepend(swipeRow);
    setTimeout(swipeLabel, 0);
    const tab = document.createElement('button');
    tab.type = 'button'; tab.id = 'tab-bar'; tab.textContent = '하단바'; tab.className = 'sl-only';
    tab.setAttribute('role', 'tab'); tab.setAttribute('aria-selected', 'false');
    // 볼륨창 미리보기 버튼은 하단바 미리보기 옆에 둠(머리줄에 있어 어느 탭 것인지 알 수 없었음)
    if (volumeButton) { const cap = barPreview.querySelector('h3'); if (cap) { cap.style.display = 'flex'; cap.style.alignItems = 'center'; cap.style.gap = '12px'; cap.append(volumeButton); } }
    const showBar = on => {
      barPanel.hidden = !on; if (on) barPanel.open = true;
      barPreview.hidden = !on; if (volumeButton) volumeButton.hidden = !on;
      if (on && splitPreview) splitPreview.hidden = true;
      tab.setAttribute('aria-selected', String(on));
    };
    tab.onclick = () => {
      for (const other of stock) {
        other.setAttribute('aria-selected', 'false');
        const p = dialog.querySelector('#' + other.getAttribute('aria-controls')); if (p) p.hidden = true;
      }
      for (const [id, , panel] of mine) { panel.hidden = true; tabList.querySelector('#tab-' + id).setAttribute('aria-selected', 'false'); }
      showBar(true);
      dialog.querySelector('.settings-body').scrollTop = 0;
    };
    tabList.querySelector('#tab-climate').after(tab);
    const leave = () => { if (!dialog.classList.contains('theme-config')) showBar(false); };
    for (const other of stock) other.addEventListener('click', leave, true);
    for (const [id] of mine) tabList.querySelector('#tab-' + id).addEventListener('click', () => { leave(); if (splitPreview) splitPreview.hidden = false; }, true);
    dialog.addEventListener('close', () => tab.setAttribute('aria-selected', 'false'));
    // The old separate entry points
    document.querySelector('#theme-settings-app')?.remove();
    document.querySelector('button[data-app="테마"]')?.remove();
  }

  const css = document.createElement('style');
  css.textContent = `
  .vehicle-settings .settings-heading{gap:12px;padding:6px 14px}
  .vehicle-settings .settings-heading h2{margin-right:6px;white-space:nowrap}
  .vehicle-settings .settings-heading .settings-tabs{flex:1;border:0;padding:0;min-width:0}
  .vehicle-settings .settings-heading .settings-tabs button{border:0;white-space:nowrap}
  .vehicle-settings .settings-heading .master-switch{display:flex;align-items:center;border:0;min-height:0;padding:0;gap:8px;flex:none;font-size:14px}
  .vehicle-settings #split-controls .master-switch[hidden]{display:none}
  .vehicle-settings #split-controls>h2{display:none}
  .vehicle-settings .sl-only h3{margin:10px 8px 2px;font-size:13px;color:var(--accent,#7fb7d4)}
  .vehicle-settings .sl-only h3:first-child{margin-top:0}
  .vehicle-settings .sl-only>p{margin:2px 8px 6px;font-size:12px;opacity:.75}
  .vehicle-settings .sl-only[hidden],.vehicle-settings.theme-config .sl-only{display:none!important}
  .vehicle-settings .sl-view{flex:none;min-height:34px;padding:2px 12px;border:1px solid var(--line);border-radius:6px;background:transparent;color:inherit;font:inherit;font-size:13px}
  .vehicle-settings .sl-view:hover{background:var(--selected)}
  .vehicle-settings #settings-notice .option-row select{width:min(40%,11em)}
  .vehicle-settings .theme-bar-preview h3 button{font:inherit;font-size:13px;font-weight:400;padding:3px 10px;border:1px solid var(--line);border-radius:6px;background:transparent;color:inherit}
  `;
  document.head.append(css);
})(0);
