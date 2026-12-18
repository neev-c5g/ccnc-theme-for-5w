// Stock notice cards (custom-split 1.0.6+): which design to keep. Four candidates
// drawn inside the right split panel area, in car pixels scaled like the panel.
// Over navigation the card stops above the theme media bar; on other screens it
// runs to the bottom of the screen (where the bar would be).
(() => {
  const screen = document.querySelector('.screen');
  const panel = screen?.querySelector('.split-preview');
  const toolbar = document.querySelector('.test-toolbar');
  const settings = document.querySelector('#split-controls');
  if (!screen || !panel || !toolbar || !settings) return;

  const style = document.createElement('style');
  style.textContent = `
  .stock-notice-region{position:absolute;z-index:9;transform-origin:top left;pointer-events:none;font-family:"Vehicle HD","Apple SD Gothic Neo",sans-serif;font-weight:400;font-synthesis:none;word-break:keep-all}
  .stock-notice-region .sn-card{position:absolute;box-sizing:border-box;background:var(--sn-bg);color:var(--sn-ink);pointer-events:auto;outline:1px solid var(--sn-edge,transparent);outline-offset:-1px}
  .stock-notice-region .sn-hd{color:var(--sn-sub)}
  .stock-notice-region .sn-bd{white-space:pre-line;line-height:1.3}
  .stock-notice-region .sn-btn{display:inline-flex;align-items:center;justify-content:center;border:0;border-radius:999px;background:var(--sn-accent);color:var(--sn-on);font:inherit;font-weight:600;cursor:pointer}
  .stock-notice-region svg{flex:none;fill:var(--sn-accent);color:var(--sn-accent)}
  .stock-notice-region svg.sn-mono{fill:var(--sn-mono);color:var(--sn-mono)}
  .stock-notice-region .sn-call svg{fill:#fff}
  .stock-notice-region .sn-ghost{display:inline-flex;align-items:center;justify-content:center;border:2px solid color-mix(in srgb,var(--sn-sub) 55%,transparent);border-radius:999px;background:none;color:var(--sn-ink);font:inherit;cursor:pointer}
  .stock-notice-region .sn-badge{display:inline-flex;align-items:center;justify-content:center;border-radius:50%;background:color-mix(in srgb,var(--sn-accent) 18%,transparent)}
  .stock-notice-region .sn-dev{font-weight:600}
  .stock-notice-region .sn-call{display:inline-flex;align-items:center;justify-content:center;width:84px;height:84px;border:0;border-radius:999px;color:#fff;font:inherit;font-size:27px;font-weight:600;cursor:pointer}
  .stock-notice-region .sn-incall{position:absolute;inset:0;box-sizing:border-box;background:var(--sn-bg);color:var(--sn-ink);pointer-events:auto;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:18px}
  .stock-notice-region .sn-timer{position:absolute;left:0;bottom:0;height:6px;background:var(--sn-accent);opacity:.7;animation:sn-timer linear forwards}
  @keyframes sn-timer{from{width:100%}to{width:0}}
  .stock-notice-region .in-x{animation:sn-x .24s ease-out both}.stock-notice-region .in-y{animation:sn-y .24s ease-out both}.stock-notice-region .in-up{animation:sn-up .24s ease-out both}
  .stock-notice-region .leaving{opacity:0;transition:opacity .2s}.stock-notice-region .in-y.leaving{opacity:1;transform:translateY(-200px)!important;transition:transform .22s ease-in}
  .stock-notice-region .sn-card.dragging{transition:none}.stock-notice-region .sn-card.spring{transition:transform .16s}
  .stock-notice-region .sn-cp{flex:none;display:inline-flex;align-items:center;justify-content:center;border-radius:14px;background:linear-gradient(#5eb4e0,#1f85b8)}.stock-notice-region .sn-cp svg{fill:#fff}
  @keyframes sn-x{from{transform:translateX(640px)}to{transform:none}}
  @keyframes sn-y{from{transform:translateY(-30px);opacity:0}to{transform:none;opacity:1}}
  @keyframes sn-up{from{transform:translateY(50px);opacity:0}to{transform:none;opacity:1}}
  .screen.sn-other footer .media,.screen.sn-other footer .route-strip{visibility:hidden}
  `;
  document.head.append(style);

  const NOTICES = [
    ['카플레이 연결', 'Apple CarPlay', 'iPhone', 'link', '카플레이로 이동', true],
    ['USB 읽는 중', 'Apple CarPlay', 'USB를 읽고 있습니다.', 'info'],
    ['통화 목록 안내', '전화', '최근 통화 목록을 다운로드할 수 없습니다.', 'warning'],
    ['Siri 안내', 'Apple CarPlay', '음성인식 버튼을 길게 누르면 Siri가 실행됩니다.', 'carplay'],
    ['지능형 공기 순환', '공조', '지능형 공기 순환이 시작됩니다.', 'air'],
    ['블루투스 연결', '블루투스', 'iPhone 연결되었습니다.', 'bluetooth'],
    ['운전 위치 기억', '운전자 위치 기억', '설정 2로 변경합니다.', 'info'],
    ['안드로이드 오토 연결', 'Android Auto 연결됨', 'Pixel', 'aa', null, 'aa'],
    ['전화 수신', '전화 수신', '현대자동차', 'phone', null, 'call'],
    ['터널 진입', '공조', '터널에 진입하여 외부 공기를 차단합니다.', 'air'],
    ['공기청정 켜짐', '공조', '공기청정 모드를 켰습니다.', 'air'],
    ['블루투스 해제', '블루투스', '블루투스 오디오 연결이 해제되었습니다.', 'bluetooth'],
    ['긴 블루투스 문구', '블루투스', '사용자의 iPhone 15 Pro 블루투스가 연결되었습니다. 전화와 블루투스 오디오를 사용할 수 있습니다.', 'bluetooth'],
  ];
  const GLYPHS = {
    warning: '<path d="M12 2.5 1.5 21h21L12 2.5zm0 4.3 7.2 12.7H4.8L12 6.8zM11 10h2v5h-2zm0 6h2v2h-2z"/>',
    answer: '<path d="M20 15.4c-1.2 0-2.4-.2-3.5-.6-.4-.1-.7 0-1 .2l-1.6 2c-2.8-1.4-5.5-3.9-6.9-6.8l2-1.7c.3-.3.3-.7.2-1-.4-1.1-.6-2.3-.6-3.5 0-.5-.4-1-1-1H4.2C3.7 3 3 3.2 3 4c0 9.3 7.7 17 17 17 .7 0 1-.6 1-1.2v-3.4c0-.6-.4-1-1-1z"/>',
    info: '<path d="M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm0 1.9a8.1 8.1 0 1 1 0 16.2 8.1 8.1 0 0 1 0-16.2zM11 10h2v7h-2zm1-4a1.3 1.3 0 1 1 0 2.6A1.3 1.3 0 0 1 12 6z"/>',
    phone: '<path d="M6.6 10.8a15 15 0 0 0 6.6 6.6l2.2-2.2c.3-.3.7-.4 1-.2 1.1.4 2.3.6 3.6.6.6 0 1 .4 1 1V20c0 .6-.4 1-1 1A17 17 0 0 1 3 4c0-.6.4-1 1-1h3.5c.6 0 1 .4 1 1 0 1.3.2 2.5.6 3.6.1.3 0 .7-.2 1z"/>',
    air: '<circle cx="8" cy="9" r="4"/><circle cx="17" cy="11" r="2"/><circle cx="13" cy="17" r="3"/>',
    link: '<rect x="2.5" y="5" width="12" height="10" rx="2" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="M5.5 18h6" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/><rect x="16" y="4" width="6" height="12" rx="1.6" fill="none" stroke="currentColor" stroke-width="1.8"/><circle cx="19" cy="13.6" r=".9"/><path d="M14.5 10h1.5" stroke="currentColor" stroke-width="1.8" stroke-dasharray="1 1"/>',
    bluetooth: '<path d="M11 2l6 5-5 5 5 5-6 5v-8l-4 4-1.4-1.4 4.6-4.6-4.6-4.6L7 6l4 4V2zm2 4.1v4.1L15 8l-2-1.9zm0 7.7v4.1l2-2.1-2-2z"/>',
  };
  const DESIGNS = {
    C: 'C 위쪽 배너 (선택됨)',
    A: 'A 현재 (패널 전체)',
    B: 'B 조금 작게 (가운데)',
    D: 'D 아래쪽 시트',
  };

  // toolbar group
  const group = document.createElement('div');
  group.className = 'control-group'; group.setAttribute('role', 'group'); group.setAttribute('aria-label', '알림 배너');
  group.innerHTML = '<b>알림 배너</b>'
    + '<label>화면 <select id="sn-screen"><option value="nav">내비게이션 (하단바 위까지)</option><option value="other">다른 화면 (하단바 자리까지)</option></select></label>';
  for (const notice of NOTICES) {
    const b = document.createElement('button'); b.type = 'button'; b.textContent = notice[0];
    b.addEventListener('click', () => show(notice)); group.append(b);
  }
  toolbar.append(group);
  const design = { value: 'C' }, where = group.querySelector('#sn-screen');
  where.addEventListener('change', () => { screen.classList.toggle('sn-other', where.value === 'other'); if (last) show(last); });

  const region = document.createElement('div');
  region.className = 'stock-notice-region'; region.hidden = true;
  screen.append(region);
  let timer = null, last = null;

  function geometry() {
    const scale = screen.clientWidth / 1920;
    const rounded = settings.elements.rounded.checked;
    const inset = rounded ? 12 : 0;
    const box = screen.getBoundingClientRect();
    let right = inset, width = rounded ? 616 : 640;
    if (!panel.hidden) {
      const r = panel.getBoundingClientRect();
      right = (box.right - r.right) / scale; width = r.width / scale;
    }
    const footer = screen.querySelector('footer');
    const bar = footer ? footer.getBoundingClientRect().height / scale : 85;
    const bottom = where.value === 'other' || settings.elements.bottom.checked ? 720 - inset : 720 - bar - inset;
    let top = inset;
    if (!panel.hidden) top = (panel.getBoundingClientRect().top - box.top) / scale;
    return { scale, rounded, left: 1920 - right - width, top, width, height: bottom - top };
  }

  // CarPlay connect: device name first, one line of status, go / close buttons, auto-dismiss bar.
  function carplay(kind, g, device, ms, heading) {
    const r = g.rounded;
    const svg = (size, pad) => `<span class="sn-badge" style="width:${size}px;height:${size}px"><svg viewBox="0 0 24 24" width="${size - pad}" height="${size - pad}" aria-hidden="true">${GLYPHS.link}</svg></span>`;
    const go = (h, f, w) => `<button type="button" class="sn-btn" style="height:${h}px;font-size:${f}px;${w ? 'flex:1' : 'padding:0 30px'}">카플레이로 이동</button>`;
    const close = (h, f, w) => `<button type="button" class="sn-ghost" style="height:${h}px;font-size:${f}px;${w ? 'flex:1' : 'padding:0 26px'}">닫기</button>`;
    const timer = `<i class="sn-timer" style="animation-duration:${ms}ms"></i>`;
    const status = (f) => `<div class="sn-hd" style="font-size:${f}px;white-space:nowrap">${heading || 'Apple CarPlay 연결됨'}</div>`;
    if (kind === 'A') return `<div class="sn-card in-x" style="inset:0;overflow:hidden;border-radius:${r ? 'var(--ui-corner,10px)' : 0};display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:30px 48px">
      ${svg(120, 44)}<div class="sn-dev" style="font-size:44px;margin-top:30px">${device}</div><div style="margin-top:10px">${status(29)}</div>
      <div style="display:flex;gap:16px;width:100%;margin-top:48px">${close(84, 30, 1)}${go(84, 30, 1)}</div>${timer}</div>`;
    if (kind === 'B') return `<div class="sn-card in-x" style="left:24px;right:24px;top:${Math.round(g.height * .16)}px;bottom:24px;overflow:hidden;border-radius:${r ? 'var(--ui-corner,10px)' : 0};box-shadow:0 12px 36px #0006;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:24px 36px">
      ${svg(100, 38)}<div class="sn-dev" style="font-size:38px;margin-top:22px">${device}</div><div style="margin-top:8px">${status(26)}</div>
      <div style="display:flex;gap:14px;width:100%;margin-top:34px">${close(76, 28, 1)}${go(76, 28, 1)}</div>${timer}</div>`;
    if (kind === 'C') return `<div class="sn-card in-y" style="left:4px;right:4px;top:4px;overflow:hidden;border-radius:${r ? 'var(--ui-corner,10px)' : 0};box-shadow:0 10px 30px #0006;display:flex;align-items:center;gap:20px;padding:22px 22px 26px">
      <span class="sn-mono" aria-hidden="true" style="flex:none;width:56px;height:56px;background:currentColor;-webkit-mask:url(./split-assets/${device.aa ? 'android_auto' : 'carplay'}-mark.svg) center/contain no-repeat;mask:url(./split-assets/${device.aa ? 'android_auto' : 'carplay'}-mark.svg) center/contain no-repeat"></span><div style="flex:1;min-width:0">${status(22)}<div class="sn-dev" style="font-size:30px">${device}</div></div>${device.aa ? '' : '<button type="button" class="sn-btn" style="height:62px;font-size:25px;padding:0 30px">열기</button>'}${timer}</div>`;
    const toBottom = where.value === 'other';
    return `<div class="sn-card in-up" style="left:16px;right:16px;bottom:${toBottom ? 0 : 16}px;overflow:hidden;border-radius:${r ? (toBottom ? 'var(--ui-corner,10px) var(--ui-corner,10px) 0 0' : 'var(--ui-corner,10px)') : 0};box-shadow:0 -8px 30px #0006;padding:28px 30px 32px">
      <div style="display:flex;align-items:center;gap:20px">${svg(84, 32)}<div><div class="sn-dev" style="font-size:36px">${device}</div>${status(25)}</div></div>
      <div style="display:flex;gap:14px;margin-top:28px">${close(76, 28, 1)}${go(76, 28, 1)}</div>${timer}</div>`;
  }

  function card(kind, g, [, head, body, icon, button, special], ms) {
    if (special === 'call') return `<div class="sn-card in-y" style="left:4px;right:4px;top:4px;min-height:156px;overflow:hidden;border-radius:${g.rounded ? 'var(--ui-corner,10px)' : 0};box-shadow:0 10px 30px #0006;display:flex;align-items:center;gap:14px;padding:20px 22px 20px 26px">
      <div style="flex:1;min-width:0"><div class="sn-hd" style="font-size:23px">${head}</div><div class="sn-dev" style="font-size:32px;margin-top:4px">${body}</div></div>
      <button type="button" class="sn-call sn-answer" aria-label="받기" style="background:#2f87b4"><svg viewBox="0 0 24 24" width="40" height="40">${GLYPHS.answer}</svg></button><button type="button" class="sn-call sn-reject" aria-label="끊기" style="background:#e5484d"><svg viewBox="0 0 24 24" width="40" height="40" style="transform:rotate(135deg)">${GLYPHS.answer}</svg></button></div>`;
    if (special === 'aa') return carplay(kind, g, Object.assign(new String(body), { aa: true }), ms, head);
    if (special) return carplay(kind, g, body, ms);
    const mark = { carplay: 'carplay', aa: 'android_auto' }[icon];
    const svg = size => mark
      ? `<span aria-hidden="true" style="display:inline-block;flex:none;width:${size}px;height:${size}px;background:currentColor;-webkit-mask:url(./split-assets/${mark}-mark.svg) center/contain no-repeat;mask:url(./split-assets/${mark}-mark.svg) center/contain no-repeat"></span>`
      : `<svg viewBox="0 0 24 24" width="${size}" height="${size}" aria-hidden="true">${GLYPHS[icon]}</svg>`;
    const btn = (h, f, px) => button ? `<button type="button" class="sn-btn" style="height:${h}px;font-size:${f}px;padding:0 ${px}px">${button}</button>` : '';
    const radius = g.rounded ? 22 : 0;
    // 사라질 때까지 남은 시간 막대 — 모든 자동 사라짐 배너에 공통(사용자 2026-12-16)
    const tm = ms ? `<i class="sn-timer" style="animation-duration:${ms}ms"></i>` : '';
    if (kind === 'A') return `<div class="sn-card in-x" style="inset:0;overflow:hidden;border-radius:${radius}px;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:14px 52px">
      ${svg(64)}<div class="sn-hd" style="font-size:28px;margin-top:24px">${head}</div>
      <div class="sn-bd" style="font-size:37.3px;margin-top:12px">${body}</div>${button ? `<div style="margin-top:40px">${btn(88, 32, 40)}</div>` : ''}${tm}</div>`;
    if (kind === 'B') return `<div class="sn-card in-x" style="overflow:hidden;left:24px;right:24px;top:${Math.round(g.height * .16)}px;bottom:24px;border-radius:${radius ? 'var(--ui-corner,10px)' : 0};box-shadow:0 12px 36px #0006;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:20px 40px">
      ${svg(54)}<div class="sn-hd" style="font-size:25px;margin-top:18px">${head}</div>
      <div class="sn-bd" style="font-size:32px;margin-top:10px">${body}</div>${button ? `<div style="margin-top:30px">${btn(76, 29, 34)}</div>` : ''}${tm}</div>`;
    // 글 길이에 맞춰 높이가 늘고 줄어듦(112~260px, 본문 최대 3줄 뒤 말줄임) — 실차 1.0.9와 같은 규칙
    if (kind === 'C') return `<div class="sn-card in-y" style="left:4px;right:4px;top:4px;min-height:112px;max-height:260px;box-sizing:border-box;overflow:hidden;border-radius:${radius ? 'var(--ui-corner,10px)' : 0};box-shadow:0 10px 30px #0006;display:flex;align-items:center;gap:22px;padding:22px 26px">
      ${svg(50)}<div style="flex:1;min-width:0"><div class="sn-hd" style="font-size:23px">${head}</div><div class="sn-bd" style="font-size:29px;margin-top:4px;display:-webkit-box;-webkit-box-orient:vertical;-webkit-line-clamp:3;overflow:hidden">${body}</div></div>${btn(64, 26, 24)}<i class="sn-timer" style="animation-duration:${ms}ms"></i>${tm}</div>`;
    const toBottom = where.value === 'other';
    return `<div class="sn-card in-up" style="overflow:hidden;left:16px;right:16px;bottom:${toBottom ? 0 : 16}px;min-height:${button ? 320 : 260}px;border-radius:${radius ? (toBottom ? 'var(--ui-corner,10px) var(--ui-corner,10px) 0 0' : 'var(--ui-corner,10px)') : 0};box-shadow:0 -8px 30px #0006;display:flex;flex-direction:column;justify-content:center;padding:26px 34px">
      <div style="display:flex;align-items:center;gap:16px">${svg(44)}<span class="sn-hd" style="font-size:25px">${head}</span></div>
      <div class="sn-bd" style="font-size:33px;margin-top:16px">${body}</div>${button ? `<div style="margin-top:24px">${btn(76, 29, 34)}</div>` : ''}${tm}</div>`;
  }

  function hide() { clearTimeout(timer); timer = null; region.hidden = true; region.innerHTML = ''; region.style.zIndex = ''; }
  window.stockNoticeShow = (notice, opts) => { show(notice); if (opts?.above) region.style.zIndex = '31'; };
  // 블루투스는 길게 와도 짧은 순정 문구로 고정(모드 StockNoticeKind.shortBluetooth와 같은 규칙).
  const shortBluetooth = m => { let t = m.replace(/\n/g, ' ').replace(/ +/g, ' ').trim(); const d = t.indexOf('. '); if (d > 0) t = t.slice(0, d + 1); return t.replace(' 블루투스가 연결되었습니다', ' 연결되었습니다').replace(' 블루투스 연결되었습니다', ' 연결되었습니다'); };
  function show(notice) {
    if (notice[3] === 'bluetooth') notice = [notice[0], notice[1], shortBluetooth(notice[2]), ...notice.slice(3)];
    hide(); last = notice;
    const g = geometry();
    const light = screen.classList.contains('light');
    region.style.cssText = `left:${g.left * g.scale}px;top:${g.top * g.scale}px;width:${g.width}px;height:${g.height}px;transform:scale(${g.scale});`
      + (screen.classList.contains('notice-pleos') ? '--ui-corner:24px;' : '--ui-corner:10px;')
      + (screen.classList.contains('notice-pleos')
        // Pleos 확정 색(사용자 사진, 2026-12-16): 카드 + 1px 테두리
        ? (light ? '--sn-mono:#141414;--sn-bg:#f0f0f3;--sn-ink:#141414;--sn-sub:#656468;--sn-accent:#35a8ed;--sn-on:#fff;--sn-edge:#e4e4e8'
                 : '--sn-mono:#f4f5f8;--sn-bg:#313236;--sn-ink:#f4f5f8;--sn-sub:#9e9fa4;--sn-accent:#35a8ed;--sn-on:#fff;--sn-edge:#444549')
        : (light ? '--sn-mono:#f5f6f4;--sn-bg:#45545f;--sn-ink:#f5f6f4;--sn-sub:#d5dce0;--sn-accent:#8edcf4;--sn-on:#10202a'
                 : '--sn-mono:#fff;--sn-bg:#34445a;--sn-ink:#f1f5f7;--sn-sub:#aebdc6;--sn-accent:#80ceef;--sn-on:#10202a'));
    // 색만 바꾸는 선택(5W·유저 커스텀·하단바와 연동): 카드 배경과 글자색만 덮어씀(style-actions.js)
    if (screen.classList.contains('notice-tint')) {
      const bg = screen.style.getPropertyValue('--notice-bg'), fg = screen.style.getPropertyValue('--notice-ink');
      if (bg && fg) region.style.cssText += `;--sn-bg:${bg};--sn-ink:${fg};--sn-sub:color-mix(in srgb,${fg} 72%,${bg});--sn-mono:${fg};--sn-edge:transparent`;
    }
    const ms = notice[5] === 'call' ? 0 : notice[4] ? 6500 : 4750;
    region.innerHTML = card(design.value, g, notice, ms);
    region.hidden = false;
    region.querySelectorAll('.sn-btn,.sn-ghost,.sn-reject').forEach(b => b.addEventListener('click', hide));
    region.querySelector('.sn-answer')?.addEventListener('click', () => {
      // Answered: the split widget opens on the existing in-call page ("전화 화면").
      hide();
      const phone = [...document.querySelectorAll('.test-toolbar button')].find(b => b.textContent === '전화 화면');
      if (phone && phone.getAttribute('aria-pressed') !== 'true') phone.click();
    });
    const el = region.firstElementChild;
    let y0 = null;
    el.addEventListener('pointerdown', e => { if (e.target.closest('button') || notice[5] === 'call') return; y0 = e.clientY; el.classList.add('dragging'); el.classList.remove('spring'); el.setPointerCapture(e.pointerId); });
    el.addEventListener('pointermove', e => { if (y0 == null) return; el.style.animation = 'none'; el.style.transform = `translateY(${Math.min(0, (e.clientY - y0) / g.scale)}px)`; });
    const end = e => { if (y0 == null) return; const dy = (e.clientY - y0) / g.scale; y0 = null; el.classList.remove('dragging');
      if (dy < -40) { clearTimeout(timer); el.style.transform = ''; el.classList.add('leaving'); timer = setTimeout(hide, 220); }
      else { el.classList.add('spring'); el.style.transform = 'translateY(0)'; } };
    el.addEventListener('pointerup', end); el.addEventListener('pointercancel', end);
    if (ms) timer = setTimeout(() => {
      region.firstElementChild?.classList.add('leaving');
      timer = setTimeout(hide, 220);
    }, ms);
  }
})();
