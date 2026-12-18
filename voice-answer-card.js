// 음성 답변 카드(실차 1.3.22): 음성인식 중에 뜨므로 분할 위젯과 무관한 독립 카드.
// 화면 오른쪽 위젯 자리, 알림 배너가 떠 있으면 그 아래에 뜨고 배너가 사라지면 위로 올라감. 12초 뒤 닫힘, 누르면 바로 닫힘.
(() => {
  'use strict';
  const screen = document.querySelector('.screen');
  if (!screen) return;
  const style = document.createElement('style');
  style.textContent = `
  .voice-answer-card{position:absolute;z-index:32;box-sizing:border-box;transform-origin:top left;width:592px;padding:22px 28px 18px;
    font-family:"Vehicle HD","Apple SD Gothic Neo",sans-serif;font-weight:400;word-break:keep-all;cursor:pointer;
    background:var(--va-bg);color:var(--va-ink);outline:1px solid var(--va-edge,transparent);outline-offset:-1px;box-shadow:0 10px 30px #0006;
    transition:top .22s ease;animation:va-in .26s ease-out both}
  .voice-answer-card[hidden]{display:none}
  .voice-answer-card .va-t{font-size:36px;font-weight:700;line-height:1.2}
  .voice-answer-card .va-s{font-size:24px;margin-top:6px;opacity:.66}
  .voice-answer-card .va-tile{margin-top:14px;border-radius:14px;background:#1d2731;color:#fff;padding:18px 22px;display:flex;align-items:center;gap:22px}
  .voice-answer-card .va-tile .va-ic{font-size:86px;line-height:1}
  .voice-answer-card .va-tile strong{font-size:58px;font-weight:400}
  .voice-answer-card .va-tile span{font-size:26px;line-height:1.35}
  .voice-answer-card .va-tile small{font-size:20px;opacity:.75}
  .voice-answer-card .va-fig{font-size:58px;line-height:1.15;margin-top:14px}
  .voice-answer-card .va-chg{font-size:30px;margin-top:4px;font-weight:700}
  .voice-answer-card .va-chg.down{color:#3d8bea}.voice-answer-card .va-chg.up{color:#e5484d}
  .voice-answer-card .va-b:empty,.voice-answer-card .va-s:empty{display:none}
  .voice-answer-card .va-b{font-size:28px;line-height:1.3;margin:14px 0 0}
  .voice-answer-card .va-f{font-size:19px;margin-top:8px;opacity:.66}
  @keyframes va-in{from{transform:translateX(640px) scale(var(--va-scale))}to{transform:scale(var(--va-scale))}}
  @media(prefers-reduced-motion:reduce){.voice-answer-card{animation:none;transition:none}}
  `;
  document.head.append(style);
  const card = document.createElement('div');
  card.className = 'voice-answer-card'; card.hidden = true;
  card.setAttribute('role', 'status'); card.setAttribute('aria-label', '음성 답변');
  screen.append(card);
  let timer = null, follow = null;
  const esc = s => String(s).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  const bannerUp = () => { const r = screen.querySelector('.stock-notice-region'); return !!r && !r.hidden; };
  function place() {
    const scale = screen.clientWidth / 1920;
    const rail = screen.classList.contains('has-shortcut-rail') ? 76 : 0;
    const pleos = screen.classList.contains('notice-pleos');
    card.style.setProperty('--va-scale', scale);
    card.style.transform = 'scale(' + scale + ')';
    card.style.width = (640 - rail - 48) + 'px';
    card.style.left = (1280 + 24) * scale + 'px';
    card.style.top = (bannerUp() ? 26 + 156 + 12 : 26) * scale + 'px';
    card.style.borderRadius = (pleos ? 24 : 10) + 'px';
  }
  function colours() {
    const light = screen.classList.contains('light'), pleos = screen.classList.contains('notice-pleos');
    const tint = screen.classList.contains('notice-tint') && !pleos ? screen.style.getPropertyValue('--notice-bg') : '';
    const set = (bg, ink, edge) => { card.style.setProperty('--va-bg', bg); card.style.setProperty('--va-ink', ink); card.style.setProperty('--va-edge', edge || 'transparent'); };
    if (tint) set(tint, screen.style.getPropertyValue('--notice-ink') || '#fff');
    else if (pleos) light ? set('#f0f0f3', '#141414', '#e4e4e8') : set('#313236', '#f4f5f8', '#444549');
    else light ? set('#45545f', '#f5f6f4') : set('#34445a', '#f1f5f7');
  }
  function hide() { clearTimeout(timer); clearInterval(follow); timer = follow = null; card.hidden = true; }
  card.addEventListener('click', hide);
  window.addEventListener('ccnc-voice-answer', () => {
    const a = window.ccncVoiceAnswer; if (!a) return;
    card.innerHTML = '<div class="va-t">' + esc(a.title) + '</div><div class="va-s">' + esc(a.subtitle) + '</div>'
      + (a.weather ? '<div class="va-tile"><span class="va-ic" aria-hidden="true">' + a.weather.icon + '</span><strong>' + a.weather.temp + '°</strong><span>' + esc(a.weather.state)
        + '<br><small>최고 ' + a.weather.high + '° · 최저 ' + a.weather.low + '° · 미세먼지 ' + esc(a.weather.dust) + '</small></span></div>' : '')
      + (a.stock ? '<div class="va-fig">' + esc(a.stock.price) + '</div><div class="va-chg ' + (a.stock.down ? 'down' : 'up') + '">' + esc(a.stock.change) + '</div>' : '')
      + '<p class="va-b">' + esc(a.body) + '</p><div class="va-f">' + esc(a.provider) + ' · 방금</div>';
    colours(); place();
    card.hidden = false; card.style.animation = 'none'; void card.offsetWidth; card.style.animation = '';
    clearTimeout(timer); clearInterval(follow);
    follow = setInterval(() => { colours(); place(); }, 250);
    timer = setTimeout(hide, 12000);
  });
})();
