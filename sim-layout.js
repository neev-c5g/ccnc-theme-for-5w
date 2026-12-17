// Groups the test controls into cards by purpose. Runs last and only moves existing controls,
// so every button keeps the behaviour its own script gave it.
(() => {
  'use strict';
  const toolbar = document.querySelector('.test-toolbar');
  if (!toolbar || toolbar.dataset.grouped) return;
  toolbar.dataset.grouped = '1';
  const controls = [...toolbar.querySelectorAll('button, label')];
  const text = el => el.textContent.trim();
  const byId = id => toolbar.querySelector('#' + id);
  const button = start => controls.find(el => el.tagName === 'BUTTON' && text(el).startsWith(start));
  const label = start => controls.find(el => el.tagName === 'LABEL' && text(el).startsWith(start));
  const switches = toolbar.querySelector('.install-switches');
  const notices = toolbar.querySelector('.control-group[aria-label="알림 배너"]');
  const plan = [
    ['앱 설정', '차 안의 설정 앱을 그대로 열어 봅니다.', [byId('split-settings-app'), byId('theme-settings-app'), ...(switches ? [...switches.children] : [])]],
    ['화면 · 스타일', '', [byId('theme'), label('화면 모드'), label('분할 위젯 스타일'), label('알림 스타일'), label('음성인식 스타일'), label('앱서랍 스타일')]],
    ['지도 · 길안내', '', [byId('guide'), byId('length'), byId('next'), byId('pointPreview'), label('지도 버튼'), byId('routePreview')]],
    ['화면 띄우기', '', [byId('volumePreview'), button('분할 위젯'), byId('callPreview'), button('음성인식에 말하기'), controls.find(el => el.tagName === 'BUTTON' && text(el) === '음성인식'), label('미디어 소스')]],
    ['공조', '', [button('공조바'), byId('warmerPreview'), label('열선 / 통풍 표시'), label('공기질 등급')]],
  ];
  const used = new Set();
  const made = [];
  for (const [title, hint, items] of plan) {
    const list = items.filter(el => el && !used.has(el));
    if (!list.length) continue;
    const group = document.createElement('div');
    group.className = 'control-group sim-card';
    group.setAttribute('role', 'group');
    group.setAttribute('aria-label', title);
    const head = document.createElement('b');
    head.textContent = title;
    group.append(head);
    if (hint) { const p = document.createElement('small'); p.textContent = hint; group.append(p); }
    for (const el of list) { used.add(el); group.append(el); }
    made.push(group);
  }
  // Anything a script added that this list does not know stays reachable in its own card.
  const rest = controls.filter(el => !used.has(el) && !(notices && notices.contains(el)) && toolbar.contains(el));
  if (rest.length) {
    const group = document.createElement('div');
    group.className = 'control-group sim-card';
    group.setAttribute('role', 'group');
    group.setAttribute('aria-label', '기타');
    const head = document.createElement('b'); head.textContent = '기타'; group.append(head);
    for (const el of rest) group.append(el);
    made.push(group);
  }
  for (const old of [...toolbar.children]) if (old !== notices) old.remove();
  for (const group of made) toolbar.insertBefore(group, notices || null);
  if (notices) notices.classList.add('sim-card', 'sim-wide');
  for (const id of ['split-settings-app', 'theme-settings-app']) byId(id)?.classList.add('sim-primary');
  // The upward swipe from the middle of the bottom bar is hard to do with a mouse: a button right under that spot does it.
  const screen = document.querySelector('.screen');
  if (screen && typeof setWarmer === 'function') {
    const rowEl = document.createElement('div');
    rowEl.className = 'swipe-row';
    const swipe = document.createElement('button');
    swipe.type = 'button'; swipe.id = 'swipeUp'; swipe.textContent = '▲ 아래에서 위로 밀기';
    swipe.title = '하단바 가운데를 아래에서 위로 미는 동작. 무엇이 열릴지는 설정의 하단바 탭 "하단 중앙 스와이프"에서 고릅니다.';
    swipe.onclick = () => {
      if (typeof window.simSwipeAction === 'function') { window.simSwipeAction(); return; }
      const layer = document.querySelector('#warmerLayer');
      setWarmer(layer ? layer.hidden : true);
    };
    rowEl.append(swipe);
    screen.after(rowEl);
  }
  // The split widget and the climate bar open from grips at the right edge: tabs just outside the screen do the same with a click.
  const widgetToggle = button('분할 위젯'), railToggle = button('공조바');
  if (screen && (widgetToggle || railToggle)) {
    const host = screen.parentElement;
    host.style.position = 'relative';
    const edge = document.createElement('div');
    edge.className = 'edge-tabs';
    const mirror = (from, cls) => {
      if (!from) return;
      const tab = document.createElement('button');
      tab.type = 'button'; tab.className = cls;
      const sync = () => { tab.textContent = from.textContent; };
      sync(); new MutationObserver(sync).observe(from, { childList: true, characterData: true, subtree: true });
      tab.onclick = () => from.click();
      edge.append(tab);
    };
    mirror(railToggle, 'edge-rail');
    mirror(widgetToggle, 'edge-widget');
    host.append(edge);
    const place = () => { edge.style.top = screen.offsetTop + 'px'; edge.style.height = screen.offsetHeight + 'px'; edge.style.left = (screen.offsetLeft + screen.offsetWidth) + 'px'; };
    place(); new ResizeObserver(place).observe(screen); window.addEventListener('resize', place);
  }
  // 자동 시연(2026-12-17): 25초 동안 아무 입력이 없으면 5초마다 기능을 하나씩 보여 줌. 화면이나 버튼을 누르면 바로 멈춤.
  // 저장되는 설정(모드·스타일 등)은 건드리지 않고, 잠깐 떴다 사라지는 것만 실행함.
  if (screen) {
    const badge = document.createElement('div');
    badge.className = 'demo-badge'; badge.hidden = true;
    badge.textContent = '자동 시연 중 · 화면이나 버튼을 누르면 멈춥니다';
    (document.querySelector('.swipe-row') || screen).after(badge);
    const pressed = el => el && el.getAttribute('aria-pressed') === 'true';
    const toggleOn = id => () => { const b = byId(id); if (!b) return null; if (!pressed(b)) b.click(); return () => { if (pressed(b)) b.click(); }; };
    const demo = [
      () => { const sel = document.querySelector('#split-controls [name=widget]'); if (!sel) return null;
        const options = [...sel.options].filter(o => !o.disabled && o.value !== 'voice' && o.value !== sel.value); if (!options.length) return null;
        sel.value = options[Math.floor(Math.random() * options.length)].value; sel.dispatchEvent(new Event('change', { bubbles: true })); return null; },
      () => { const list = notices ? [...notices.querySelectorAll('button')].filter(b => b.textContent !== '전화 수신') : []; if (!list.length) return null;
        list[Math.floor(Math.random() * list.length)].click(); return null; },
      () => { const b = byId('volumePreview'); if (b) b.click(); return null; },
      toggleOn('warmerPreview'), toggleOn('callPreview'), toggleOn('pointPreview'), toggleOn('routePreview'),
      () => { if (typeof showPanel !== 'function') return null; showPanel('Apps'); return () => showPanel(''); },
    ];
    let lastInput = Date.now(), lastRun = 0, undo = null, lastIndex = -1, running = false, forced = false;
    const label = () => { if (demoButton) { demoButton.textContent = running || forced ? '■ 자동 시연 멈추기' : '▶ 자동 시연'; demoButton.setAttribute('aria-pressed', String(running || forced)); } };
    const stop = () => { lastInput = Date.now(); forced = false; if (!running) { label(); return; } running = false; badge.hidden = true; if (undo) { try { undo(); } catch {} undo = null; } label(); };
    // 버튼으로 바로 시작 / 멈춤 (기다리지 않아도 됨)
    const demoButton = document.createElement('button');
    demoButton.type = 'button'; demoButton.id = 'demoToggle'; demoButton.textContent = '▶ 자동 시연';
    demoButton.onclick = () => { if (running || forced) { stop(); return; } forced = true; lastRun = 0; label(); };
    const swipeRow = document.querySelector('.swipe-row'); if (swipeRow) swipeRow.append(demoButton);
    for (const type of ['pointerdown', 'keydown', 'wheel', 'touchstart']) document.addEventListener(type, e => { if (e.isTrusted && !(e.target instanceof Element && e.target.closest('#demoToggle'))) stop(); }, { capture: true, passive: true });
    setInterval(() => {
      const now = Date.now();
      if (document.hidden || document.querySelector('dialog[open]')) { if (running || forced) stop(); else lastInput = Date.now(); return; }
      if ((!forced && now - lastInput < 25000) || now - lastRun < 5000) return;
      if (undo) { try { undo(); } catch {} undo = null; }
      let index = Math.floor(Math.random() * demo.length); if (index === lastIndex) index = (index + 1) % demo.length;
      lastIndex = index; lastRun = now; running = true; badge.hidden = false; label();
      try { undo = demo[index]() || null; } catch { undo = null; }
    }, 1000);
  }
  const style = document.createElement('style');
  style.textContent = `
  .test-toolbar{display:grid;grid-template-columns:repeat(auto-fit,minmax(300px,1fr));gap:12px;align-items:start;margin-top:16px}
  .test-toolbar .sim-card{margin:0;padding:12px 14px;border:1px solid #36434b;background:#19242b;border-radius:12px;align-content:flex-start;gap:8px}
  .test-toolbar .sim-card>b{flex-basis:100%;margin:0;font-size:14px;color:#edf3f5}
  .test-toolbar .sim-card>small{flex-basis:100%;margin:-4px 0 2px;font-size:12px;color:#9fb0b6}
  .test-toolbar .sim-wide{grid-column:1/-1}
  .test-toolbar .sim-card label{display:inline-flex;align-items:center;gap:6px;font-size:13px;color:#cfdade}
  .test-toolbar .sim-card select{min-height:36px;background:#233039;color:#edf3f5;border:1px solid #41515b;border-radius:8px;padding:4px 8px;font:inherit;font-size:13px}
  .test-toolbar .sim-card button{min-height:38px}
  .test-toolbar button.sim-primary{flex:1 1 130px;min-height:44px;background:#1f4f63;border-color:#5aa7c4;color:#e6f7ff;font-weight:600}
  .test-toolbar button.sim-primary:hover{background:#2a6781}
  .swipe-row{display:flex;justify-content:center;max-width:1600px;margin:6px auto 0}
  .swipe-row button{min-height:34px;padding:4px 18px;font:inherit;font-size:13px;background:#233039;color:#edf3f5;border:1px solid #41515b;border-radius:0 0 12px 12px;border-top:0}
  .swipe-row button:hover{background:#31434c}
  .demo-badge{max-width:1600px;margin:8px auto 0;text-align:center;font-size:12px;color:#9fb0b6}
  .demo-badge[hidden]{display:none}
  .swipe-row{gap:8px}
  .swipe-row #demoToggle[aria-pressed=true]{background:#1f4f63;border-color:#5aa7c4;color:#e6f7ff}
  .edge-tabs{position:absolute;width:34px;pointer-events:none}
  .edge-tabs button{position:absolute;left:0;width:34px;padding:10px 0;pointer-events:auto;writing-mode:vertical-rl;font:inherit;font-size:12px;letter-spacing:.04em;background:#233039;color:#edf3f5;border:1px solid #41515b;border-left:0;border-radius:0 12px 12px 0;white-space:nowrap}
  .edge-tabs button:hover{background:#31434c}
  .edge-tabs .edge-rail{top:0}
  .edge-tabs .edge-widget{top:50%;transform:translateY(-50%)}
  @media(max-width:900px){.edge-tabs{display:none}}
  `;
  document.head.append(style);
})();
