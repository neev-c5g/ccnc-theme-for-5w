// 화면 · 스타일 카드: 줄마다 왼쪽은 설정, 오른쪽은 그 설정을 바로 눌러 볼 수 있는 버튼(2026-12-18).
// 버튼은 기존 버튼을 그대로 누르기만 하므로 동작은 원래 스크립트와 같음.
(() => {
  'use strict';
  const toolbar = document.querySelector('.test-toolbar');
  const card = toolbar?.querySelector('.sim-card[aria-label="화면 · 스타일"]');
  const screen = document.querySelector('.screen');
  if (!card || !screen || card.dataset.rows) return;
  card.dataset.rows = '1';
  const all = [...toolbar.querySelectorAll('button, label')];
  const text = el => el.textContent.trim();
  const label = start => [...card.querySelectorAll('label')].find(el => text(el).startsWith(start));
  const button = start => all.find(el => el.tagName === 'BUTTON' && text(el).startsWith(start));
  const make = (title) => { const b = document.createElement('button'); b.type = 'button'; b.textContent = title; return b; };
  const row = (left, right) => {
    if (!left) return;
    const r = document.createElement('div'); r.className = 'style-row';
    r.append(left); if (right) r.append(right); card.append(r);
  };
  // 원래 버튼의 글자(열기/닫기)를 그대로 따라가는 버튼
  const mirror = from => {
    if (!from) return null;
    const b = make(text(from));
    const sync = () => { b.textContent = text(from); const p = from.getAttribute('aria-pressed'); if (p != null) b.setAttribute('aria-pressed', p); };
    sync(); new MutationObserver(sync).observe(from, { childList: true, characterData: true, subtree: true, attributes: true, attributeFilter: ['aria-pressed'] });
    b.onclick = () => from.click();
    return b;
  };

  // 화면 모드: 라이트 / 블랙 전환 버튼을 맨 오른쪽으로
  row(label('화면 모드'), card.querySelector('#theme'));

  // 색상 줄: 지금 보이는 모드(라이트/블랙)의 값을 바꿈. 설정 창의 같은 항목과 연결.
  const colorRow = (owner, title) => {
    const source = () => document.querySelector('select[name=' + owner + '-' + (screen.classList.contains('light') ? 'light' : 'dark') + ']');
    if (!source()) return;
    const l = document.createElement('label');
    const name = document.createElement('span');
    const sel = document.createElement('select'); sel.setAttribute('aria-label', title);
    sel.innerHTML = source().innerHTML;
    const color = document.createElement('input'); color.type = 'color'; color.setAttribute('aria-label', title + ' 커스텀');
    const colorOf = s => s.closest('fieldset')?.querySelector('input[type=color][aria-label^="' + (s.name.endsWith('-light') ? '라이트' : '블랙') + '"]');
    const sync = () => { const s = source(); if (!s) return;
      name.textContent = title + ' (' + (s.name.endsWith('-light') ? '라이트' : '블랙') + ') ';
      [...sel.options].forEach((o, i) => { o.disabled = s.options[i]?.disabled || false; });
      sel.value = s.value; sel.disabled = !!s.closest('fieldset')?.disabled;
      const c = colorOf(s); color.hidden = s.value !== 'custom' || !c; if (c) color.value = c.value; };
    sel.onchange = () => { const s = source(); s.value = sel.value; s.dispatchEvent(new Event('change', { bubbles: true })); sync(); };
    color.oninput = () => { const c = colorOf(source()); if (!c) return; c.value = color.value; c.dispatchEvent(new Event('input', { bubbles: true })); };
    for (const m of ['light', 'dark']) document.querySelector('select[name=' + owner + '-' + m + ']')?.addEventListener('change', sync);
    new MutationObserver(sync).observe(screen, { attributes: true, attributeFilter: ['class'] });
    const set = source().closest('fieldset'); if (set) new MutationObserver(sync).observe(set, { attributes: true, attributeFilter: ['disabled'] });
    l.append(name, sel); sync();
    row(l, color);
  };
  colorRow('theme', '하단바 색상');

  // 분할 위젯 스타일 + 분할 위젯 열기/닫기
  // 분할 위젯 스타일: ccNC / Pleos / 하단바와 연동(ccNC 모양에 하단바 색을 따라감)을 한 번에 고름
  const splitLabel = label('분할 위젯 스타일'), splitStyle = splitLabel?.querySelector('select');
  const splitColors = ['light', 'dark'].map(m => document.querySelector('select[name=split-' + m + ']')).filter(Boolean);
  if (splitStyle && splitColors.length) {
    const combo = document.createElement('select'); combo.setAttribute('aria-label', '분할 위젯 스타일 선택');
    combo.innerHTML = '<option value="ccnc">ccNC</option><option value="pleos">Pleos</option><option value="linked">하단바와 연동</option>';
    const fire = el => el.dispatchEvent(new Event('change', { bubbles: true }));
    const current = () => splitColors.find(c => c.name === 'split-' + (screen.classList.contains('light') ? 'light' : 'dark')) || splitColors[0];
    const syncCombo = () => { combo.value = splitStyle.value === 'pleos' ? 'pleos' : current().value === 'linked' ? 'linked' : 'ccnc'; };
    combo.onchange = () => {
      const want = combo.value;
      if (splitStyle.value !== (want === 'pleos' ? 'pleos' : 'ccnc')) { splitStyle.value = want === 'pleos' ? 'pleos' : 'ccnc'; fire(splitStyle); }
      if (want === 'linked') for (const c of splitColors) { if (c.value !== 'linked' && !c.querySelector('[value=linked]')?.disabled) { c.value = 'linked'; fire(c); } }
      if (want === 'ccnc') for (const c of splitColors) { if (c.value === 'linked') { c.value = 'ccnc'; fire(c); } }
      syncCombo();
    };
    splitStyle.addEventListener('change', syncCombo);
    for (const c of splitColors) c.addEventListener('change', syncCombo);
    new MutationObserver(syncCombo).observe(screen, { attributes: true, attributeFilter: ['class'] });
    splitStyle.hidden = true; splitStyle.style.display = 'none';
    splitLabel.append(combo); syncCombo();
  }
  row(splitLabel, mirror(button('분할 위젯')));
  // 분할 위젯 색상: 하단바와 연동 포함
  colorRow('split', '분할 위젯 색상');

  // 알림 스타일 + 알림 하나를 무작위로 띄우기
  const notices = toolbar.querySelector('.control-group[aria-label="알림 배너"]');
  const random = make('알림 띄우기');
  let lastNotice = -1;
  random.onclick = () => {
    const list = notices ? [...notices.querySelectorAll('button')].filter(b => text(b) !== '전화 수신') : [];
    if (!list.length) return;
    let i = Math.floor(Math.random() * list.length); if (i === lastNotice) i = (i + 1) % list.length;
    lastNotice = i; list[i].click();
  };
  row(label('알림 스타일'), random);

  // 음성인식 스타일 + 음성인식에 말하기
  const talk = button('음성인식에 말하기');
  const say = make('음성인식에 말하기'); say.onclick = () => talk?.click();
  row(label('음성인식 스타일'), talk ? say : null);

  // 앱서랍 스타일 + 앱 서랍 열기/닫기
  const sheet = document.querySelector('.sheet');
  const apps = make('앱 서랍 열기');
  const open = () => !!sheet && !sheet.hidden && sheet.classList.contains('apps-sheet');
  const syncApps = () => { apps.textContent = open() ? '앱 서랍 닫기' : '앱 서랍 열기'; apps.setAttribute('aria-pressed', String(open())); };
  apps.onclick = () => { if (typeof showPanel === 'function') showPanel(open() ? '' : 'Apps'); syncApps(); };
  if (sheet) new MutationObserver(syncApps).observe(sheet, { attributes: true, attributeFilter: ['hidden', 'class'] });
  syncApps();
  row(label('앱서랍 스타일'), apps);

  const style = document.createElement('style');
  style.textContent = `
  .test-toolbar .sim-card .style-row{display:flex;align-items:center;justify-content:space-between;gap:8px;flex-basis:100%;min-height:38px}
  .test-toolbar .sim-card .style-row>label{flex:1 1 auto;min-width:0;white-space:nowrap}
  .test-toolbar .sim-card .style-row>button{flex:none;min-width:0;padding-left:10px;padding-right:10px;white-space:nowrap}
  .test-toolbar .sim-card .style-row>button[aria-pressed=true]{background:#1f4f63;border-color:#5aa7c4;color:#e6f7ff}
  .test-toolbar .sim-card .style-row input[type=color]{flex:none;width:44px;height:36px;padding:2px;background:#233039;border:1px solid #41515b;border-radius:8px}
  .test-toolbar .sim-card .style-row input[type=color][hidden]{display:none}
  `;
  document.head.append(style);
})();
