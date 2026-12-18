// 테마 설정 창을 차의 통합 설정 화면(1.3.25)과 같은 구성으로 맞춤: 탭 이름, 항목 이름과 순서, 스타일 탭의 요소별 선택, 버전 표시.
(() => {
  const init = tries => {
    const dialog = document.querySelector('dialog .settings-body')?.closest('dialog');
    const styleCard = document.querySelector('select[aria-label="하단바 스타일 선택"]');
    const ready = dialog && styleCard && dialog.querySelector('#settings-style') && dialog.querySelector('#settings-notice') && dialog.querySelector('#centerSwipe') && dialog.querySelector('#tab-bar');
    if (!ready) { if (tries < 100) setTimeout(() => init(tries + 1), 100); return; }
    const q = (s, r) => (r || dialog).querySelector(s);
    const rename = (node, text) => { if (!node) return; for (const n of node.childNodes) if (n.nodeType === 3 && n.textContent.trim()) { n.textContent = text; return; } node.prepend(text); };
    const labelOf = (root, text) => [...root.querySelectorAll('label')].find(l => [...l.childNodes].some(n => n.nodeType === 3 && n.textContent.trim() === text));
    const h3 = text => { const h = document.createElement('h3'); h.textContent = text; return h; };
    const optionRow = (text, control) => { const l = document.createElement('label'); l.className = 'option-row'; l.append(text, control); return l; };

    // 머리줄: 설치 버전(차: 제목 아래 "New Generation Theme <버전>")
    const title = q('#settings-title');
    const install = [...document.querySelectorAll('a')].find(a => a.textContent.includes('설치하기 ·'));
    if (title && !q('.settings-version')) {
      const v = document.createElement('small'); v.className = 'settings-version';
      v.textContent = 'New Generation Theme ' + (install ? install.textContent.split('·')[1].trim() : '');
      v.style.cssText = 'font-size:12px;font-weight:400;opacity:.65;margin:0 12px 0 -4px;white-space:nowrap;align-self:center';
      title.after(v);
    }

    // 탭 이름
    rename(q('#tab-notice'), '알림 · 전화');

    // 화면 탭
    const display = q('#split-controls');
    if (display) {
      const fields = q('.fields', display), switches = q('.switches', display);
      const warmer = labelOf(display, '열선 / 통풍 표시'), rounded = labelOf(display, '둥근 모서리'), bottom = labelOf(display, '패널로 하단바 가리기');
      rename(warmer, '열선 / 통풍 버튼 표시'); rename(bottom, '하단바 가리기');
      if (switches && rounded) { switches.before(h3('분할 패널')); switches.prepend(rounded); }
      if (switches && warmer) { const second = h3('열선 / 통풍 · 시계'); switches.after(second); second.after(warmer); if (bottom) warmer.after(bottom); }
      void fields;
    }

    // 스타일 탭: 요소마다 선택 하나(하단바 / 분할 위젯 / 알림 / 음성인식 / 앱 서랍), 값은 화면 아래 스타일 카드와 같은 것
    const style = q('#settings-style');
    const mode = labelOf(style, '화면 모드');
    for (const child of [...style.children]) if (child !== mode) child.hidden = true, child.dataset.matchHidden = '1';
    const TITLES = ['하단바 스타일', '분할 위젯 스타일', '알림 스타일', '음성인식 스타일', '앱 서랍 스타일'];
    const mirrors = [];
    const first = h3('스타일'); style.prepend(first);
    let after = first;
    for (const name of TITLES) {
      const source = document.querySelector('select[aria-label="' + name + ' 선택"]'), sourceColor = document.querySelector('input[aria-label="' + name + ' 커스텀 색상"]');
      if (!source) continue;
      const sel = document.createElement('select'); sel.setAttribute('aria-label', name + ' (설정)');
      for (const o of source.options) sel.add(new Option(o.text, o.value));
      const color = document.createElement('input'); color.type = 'color'; color.setAttribute('aria-label', name + ' 유저 커스텀 색상 (설정)'); color.style.cssText = 'width:44px;height:30px;padding:0;margin-left:8px';
      sel.onchange = () => { source.value = sel.value; source.dispatchEvent(new Event('change', { bubbles: true })); sync(); };
      color.oninput = () => { if (!sourceColor) return; sourceColor.value = color.value; sourceColor.dispatchEvent(new Event('input', { bubbles: true })); };
      const holder = document.createElement('span'); holder.style.cssText = 'display:flex;align-items:center;justify-content:flex-end;flex:1'; holder.append(sel, color);
      const r = optionRow(name, holder); after.after(r); after = r;
      mirrors.push({ source, sourceColor, sel, color });
    }
    const skinKey = 'ccnc-simulator-voice-skin';
    const skin = document.createElement('select'); skin.setAttribute('aria-label', '음성인식 화면');
    skin.add(new Option('순정', 'stock')); skin.add(new Option('스타일에 맞춤', 'theme'));
    try { skin.value = localStorage.getItem(skinKey) || 'theme'; } catch { skin.value = 'theme'; }
    skin.onchange = () => { try { localStorage.setItem(skinKey, skin.value); } catch {} };
    skin.title = '차에서는 "순정"을 고르면 음성인식 화면이 순정 모양으로 나옵니다. 시뮬레이터는 스타일에 맞춘 화면만 보여 줍니다.';
    const skinRow = optionRow('음성인식 화면', skin); after.after(skinRow);
    const modeHead = h3('화면 모드'); skinRow.after(modeHead); if (mode) modeHead.after(mode);
    function sync() { for (const m of mirrors) { if (m.sel.value !== m.source.value) m.sel.value = m.source.value; const custom = m.source.value === 'custom'; m.color.hidden = !custom; if (custom && m.sourceColor && m.color.value !== m.sourceColor.value) m.color.value = m.sourceColor.value; } }
    sync(); setInterval(() => { if (dialog.open) sync(); }, 400);

    // 알림 · 전화 탭
    const noticeHead = q('#settings-notice h3'); if (noticeHead) noticeHead.textContent = '알림 표시 방식';

    // 위젯 탭
    const widgetHead = q('#settings-widgets h3'); if (widgetHead) widgetHead.textContent = '위젯 선택 및 순서';

    // 공조바 탭: 우측 공조바, 공조바 배치, 시트 버튼 순서, 공조바로 하단바 덮기
    const climate = q('#settings-climate');
    if (climate) {
      rename(labelOf(climate, '공조바 사용'), '우측 공조바');
      const cover = labelOf(climate, '공조바로 하단바 덮기'), help = q('#seat-cycle-help', climate);
      if (cover && help) help.after(cover);
    }

    // 하단바 탭: 재생바 색상, 우측 원형 버튼, 버튼 동작 / 하단 중앙 스와이프: 아래에서 위로 밀기 (배경색은 스타일 탭의 "하단바 스타일")
    const bar = q('#settings-buttons');
    if (bar) {
      const swipe = q('#centerSwipe', bar).closest('label'), right = q('#style', bar).closest('label'), target = q('#targetLabel', bar), shortcut = q('#shortcutLabel', bar);
      const progress = q('select[name="progress-color"]', bar)?.closest('label');
      const background = [...bar.querySelectorAll('fieldset.palette-options')].find(f => f.querySelector('select[name="theme-light"]'));
      if (background) background.hidden = true;
      rename(right, '우측 원형 버튼'); rename(swipe, '아래에서 위로 밀기');
      const top = h3('하단바'), swipeHead = h3('하단 중앙 스와이프');
      const anchor = q('summary', bar) || bar.firstElementChild;
      anchor.after(top);
      let at = top;
      for (const node of [progress, right, target, shortcut, swipeHead, swipe]) if (node) { at.after(node); at = node; }
    }
  };
  init(0);
})();
