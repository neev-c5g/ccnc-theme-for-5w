// 화면 · 스타일 카드(2026-12-18): 요소마다 같은 선택지 하나로 고름.
//   ccNC / 5W / Pleos / 유저 커스텀 / 하단바와 연동(하단바 제외). 음성인식·앱 서랍은 ccNC / Pleos 두 가지.
// 모양(모서리)은 Pleos일 때만 Pleos, 나머지는 ccNC 모양에 색만 바뀜. 연동은 하단바가 고른 것을 그대로 따라감.
// 오른쪽 버튼은 그 요소를 바로 띄워 보는 버튼이고, 기존 버튼을 그대로 누름.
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
  const make = title => { const b = document.createElement('button'); b.type = 'button'; b.textContent = title; return b; };
  const fire = (el, type = 'change') => el.dispatchEvent(new Event(type, { bubbles: true }));
  const mode = () => screen.classList.contains('light') ? 'light' : 'dark';
  const row = (left, ...right) => {
    if (!left) return;
    const r = document.createElement('div'); r.className = 'style-row';
    r.append(left, ...right.filter(Boolean)); card.append(r);
  };
  const mirror = from => {
    if (!from) return null;
    const b = make(text(from));
    const sync = () => { b.textContent = text(from); const p = from.getAttribute('aria-pressed'); if (p != null) b.setAttribute('aria-pressed', p); };
    sync(); new MutationObserver(sync).observe(from, { childList: true, characterData: true, subtree: true, attributes: true, attributeFilter: ['aria-pressed'] });
    b.onclick = () => from.click();
    return b;
  };

  // 기존 설정(차 설정 창과 같은 값)
  const styleOf = name => label(name)?.querySelector('select');
  const src = {
    split: styleOf('분할 위젯 스타일'), notice: styleOf('알림 스타일'), voice: styleOf('음성인식 스타일'), drawer: styleOf('앱서랍 스타일'),
    bar: { light: document.querySelector('select[name=theme-light]'), dark: document.querySelector('select[name=theme-dark]') },
    splitColor: { light: document.querySelector('select[name=split-light]'), dark: document.querySelector('select[name=split-dark]') },
  };
  const colorInput = s => s?.closest('fieldset')?.querySelector('input[type=color][aria-label^="' + (s.name.endsWith('-light') ? '화이트' : '블랙') + '"]');
  const FIVE = { light: '#f5f2f0', dark: '#353638' }, PLEOS = { light: '#ffffff', dark: '#131417' }, BAR_CC = { light: '#50616d', dark: '#26343e' };
  const DRAWER_CC = { light: '#45545f', dark: '#202a32' };
  const lum = hex => { const [r, g, b] = [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16) / 255).map(v => v <= .04045 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4); return .2126 * r + .7152 * g + .0722 * b; };
  const ink = hex => lum(hex) > .179 ? '#121619' : '#ffffff';

  const KEY = 'ccnc-sim-style-v2';
  let saved = {}; try { saved = JSON.parse(localStorage.getItem(KEY)) || {}; } catch {}
  const ELEMENTS = ['bar', 'split', 'notice', 'voice', 'drawer'];
  const OPTIONS = [['ccnc', 'ccNC'], ['5w', '5W'], ['pleos', 'Pleos'], ['custom', '유저 커스텀'], ['linked', '하단바와 연동']];
  // 하단바는 연동 없음. 음성인식·앱 서랍은 ccNC 또는 Pleos만(2026-12-18).
  const valid = (el, v) => OPTIONS.some(([k]) => k === v) && !(el === 'bar' && v === 'linked') && !((el === 'voice' || el === 'drawer') && v !== 'ccnc' && v !== 'pleos');
  // 처음에는 지금 화면에 적용된 값에서 가져옴
  const derive = el => {
    if (el === 'bar') { const v = src.bar[mode()]?.value; return valid('bar', v) ? v : 'ccnc'; }
    if (src[el]?.value === 'pleos') return 'pleos';
    if (el === 'split') { const v = src.splitColor[mode()]?.value; return valid('split', v) && v !== 'pleos' ? v : 'ccnc'; }
    return 'ccnc';
  };
  const choice = {}, color = {};
  for (const el of ELEMENTS) {
    choice[el] = valid(el, saved[el]) ? saved[el] : derive(el);
    color[el] = /^#[0-9a-f]{6}$/i.test(saved[el + '-color'] || '') ? saved[el + '-color'] : (el === 'bar' ? colorInput(src.bar[mode()])?.value : null) || '#3a82e4';
  }
  const save = () => { const out = {}; for (const el of ELEMENTS) { out[el] = choice[el]; out[el + '-color'] = color[el]; } try { localStorage.setItem(KEY, JSON.stringify(out)); } catch {} };

  const ui = {};
  let applying = false;
  const set = (sel, v) => { if (sel && sel.value !== v && [...sel.options].some(o => o.value === v && !o.disabled)) { sel.value = v; fire(sel); } };
  const setColor = (sel, v) => { const c = colorInput(sel); if (c && c.value.toLowerCase() !== v.toLowerCase()) { c.value = v; fire(c, 'input'); } };
  // 연동이면 하단바가 고른 것을 그대로 씀
  const resolve = el => choice[el] === 'linked' ? { c: choice.bar, col: color.bar, linked: true } : { c: choice[el], col: color[el], linked: false };
  const barColor = m => choice.bar === 'custom' ? color.bar : choice.bar === '5w' ? FIVE[m] : choice.bar === 'pleos' ? PLEOS[m] : BAR_CC[m];

  function apply() {
    if (applying) return; applying = true;
    try {
      const m = mode();
      for (const k of ['light', 'dark']) { if (choice.bar === 'custom') setColor(src.bar[k], color.bar); set(src.bar[k], choice.bar); }
      const s = resolve('split');
      set(src.split, s.c === 'pleos' ? 'pleos' : 'ccnc');
      if (s.c !== 'pleos') for (const k of ['light', 'dark']) {
        if (s.linked) set(src.splitColor[k], 'linked');
        else { if (s.c === 'custom') setColor(src.splitColor[k], s.col); set(src.splitColor[k], s.c); }
      }
      for (const el of ['notice', 'voice', 'drawer']) {
        const r = resolve(el);
        set(src[el], r.c === 'pleos' ? 'pleos' : 'ccnc');
        const bg = r.c === 'pleos' ? null : r.linked ? barColor(m) : r.c === '5w' ? FIVE[m] : r.c === 'custom' ? r.col : el === 'drawer' ? DRAWER_CC[m] : null;
        screen.classList.toggle(el + '-tint', !!bg);
        if (bg) { screen.style.setProperty('--' + el + '-bg', bg); screen.style.setProperty('--' + el + '-ink', ink(bg)); }
        else { screen.style.removeProperty('--' + el + '-bg'); screen.style.removeProperty('--' + el + '-ink'); }
      }
      for (const el of ELEMENTS) { ui[el].sel.value = choice[el]; ui[el].color.hidden = choice[el] !== 'custom'; ui[el].color.value = color[el]; }
    } finally { applying = false; }
  }

  const TITLES = { bar: '하단바 스타일', split: '분할 위젯 스타일', notice: '알림 스타일', voice: '음성인식 스타일', drawer: '앱 서랍 스타일' };
  const control = el => {
    const l = document.createElement('label'); l.textContent = TITLES[el] + ' ';
    const sel = document.createElement('select'); sel.setAttribute('aria-label', TITLES[el] + ' 선택'); // 예전 선택과 이름이 겹치면 다른 스크립트가 이 선택을 건드림
    for (const [v, t] of OPTIONS) if (valid(el, v)) sel.add(new Option(t, v));
    const c = document.createElement('input'); c.type = 'color'; c.setAttribute('aria-label', TITLES[el] + ' 커스텀 색상');
    sel.onchange = () => { choice[el] = sel.value; save(); apply(); };
    c.oninput = () => { color[el] = c.value; save(); apply(); };
    l.append(sel); ui[el] = { sel, color: c };
    return [l, c];
  };

  // 화면 모드: 화이트 / 블랙 전환 버튼을 맨 오른쪽으로
  row(label('화면 모드'), card.querySelector('#theme'));
  row(...control('bar'));

  // 예전 스타일 선택(ccNC/Pleos만)은 설정 창과 값만 주고받도록 남기고 카드에서는 감춤
  const hold = document.createElement('div'); hold.hidden = true; card.append(hold);
  for (const name of ['분할 위젯 스타일', '알림 스타일', '음성인식 스타일', '앱서랍 스타일']) { const old = label(name); if (old) hold.append(old); }

  row(...control('split'), mirror(button('분할 위젯')));

  const notices = toolbar.querySelector('.control-group[aria-label="알림 배너"]');
  const random = make('알림 띄우기');
  let lastNotice = -1;
  random.onclick = () => {
    const list = notices ? [...notices.querySelectorAll('button')].filter(b => text(b) !== '전화 수신') : [];
    if (!list.length) return;
    let i = Math.floor(Math.random() * list.length); if (i === lastNotice) i = (i + 1) % list.length;
    lastNotice = i; list[i].click();
  };
  row(...control('notice'), random);

  const talk = button('음성인식에 말하기');
  const say = make('음성인식에 말하기'); say.onclick = () => talk?.click();
  row(...control('voice'), talk ? say : null);

  const sheet = document.querySelector('.sheet');
  const apps = make('앱 서랍 열기');
  const open = () => !!sheet && !sheet.hidden && sheet.classList.contains('apps-sheet');
  const syncApps = () => { apps.textContent = open() ? '앱 서랍 닫기' : '앱 서랍 열기'; apps.setAttribute('aria-pressed', String(open())); };
  apps.onclick = () => { if (typeof showPanel === 'function') showPanel(open() ? '' : 'Apps'); syncApps(); };
  if (sheet) new MutationObserver(syncApps).observe(sheet, { attributes: true, attributeFilter: ['hidden', 'class'] });
  syncApps();
  row(...control('drawer'), apps);

  // 설정 창에서 바꾼 값은 이 카드에도 반영
  // 예전 선택은 ccNC/Pleos(모양)만 알기 때문에, 모양이 지금 고른 것과 달라졌을 때만 받아들임
  const adopt = el => () => { if (applying || !src[el]) return; const implied = resolve(el).c === 'pleos' ? 'pleos' : 'ccnc'; if (src[el].value === implied) return; choice[el] = src[el].value === 'pleos' ? 'pleos' : 'ccnc'; save(); apply(); };
  for (const el of ['split', 'notice', 'voice', 'drawer']) src[el]?.addEventListener('change', adopt(el));
  for (const k of ['light', 'dark']) { src.bar[k]?.addEventListener('change', () => { if (applying) return; const v = src.bar[k].value; if (valid('bar', v) && v !== choice.bar) { choice.bar = v; save(); apply(); } }); }
  new MutationObserver(apply).observe(screen, { attributes: true, attributeFilter: ['class'] });

  const style = document.createElement('style');
  style.textContent = `
  .test-toolbar .sim-card .style-row{display:flex;align-items:center;gap:8px;flex-basis:100%;min-height:38px}
  .test-toolbar .sim-card .style-row>label{flex:1 1 auto;min-width:0;white-space:nowrap}
  .test-toolbar .sim-card .style-row>button{flex:none;min-width:0;padding-left:10px;padding-right:10px;white-space:nowrap}
  .test-toolbar .sim-card .style-row>button[aria-pressed=true]{background:#1f4f63;border-color:#5aa7c4;color:#e6f7ff}
  .test-toolbar .sim-card .style-row input[type=color]{flex:none;width:44px;height:36px;padding:2px;background:#233039;border:1px solid #41515b;border-radius:8px}
  .test-toolbar .sim-card .style-row input[type=color][hidden]{display:none}
  /* 색만 바꾸는 선택(5W·유저 커스텀·하단바와 연동): ccNC 모양 그대로 배경과 글자색만 */
  .screen.notice-tint>.air-clean-notice{background:var(--notice-bg);color:var(--notice-ink);box-shadow:none}
  .screen.voice-tint:not(.voice-pleos) .voice-preview .voice-text,.screen.voice-tint:not(.voice-pleos) .voice-preview .voice-text.heard{background:var(--voice-bg);color:var(--voice-ink)}
  .screen.voice-tint:not(.voice-pleos) .voice-preview .voice-text b{color:inherit;font-weight:600}
  .screen.drawer-tint:not(.drawer-pleos) .sheet.apps-sheet{background:var(--drawer-bg);color:var(--drawer-ink)}
  `;
  document.head.append(style);
  apply();
})();
