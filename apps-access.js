// Apps 진입로 경고 + 미디어 길게 누르기(테마 설정 열기). 차: 1.3.23
(() => {
  const init = tries => {
    const swipe = document.querySelector('#centerSwipe'), right = document.querySelector('#style'), target = document.querySelector('#target');
    const media = document.querySelector('.screen footer .media'), screen = document.querySelector('.screen');
    if (!swipe || !right || !target || !media || !screen) { if (tries < 80) setTimeout(() => init(tries + 1), 100); return; }
    const hasApps = () => swipe.value === 'apps' || (right.checked && target.value === 'Apps');
    const read = () => ({ swipe: swipe.value, right: right.checked, target: target.value });
    let kept = read();
    const fire = node => node.dispatchEvent(new Event('change', { bubbles: true }));
    const restore = () => {
      const now = read(); quiet = true;
      if (now.swipe !== kept.swipe) { swipe.value = kept.swipe; fire(swipe); }
      if (now.right !== kept.right) { right.checked = kept.right; fire(right); }
      if (now.target !== kept.target) { target.value = kept.target; fire(target); }
      quiet = false;
    };
    let quiet = false, box = null;
    const close = () => { if (box) { box.remove(); box = null; } };
    const warn = () => {
      close();
      const r = screen.getBoundingClientRect();
      box = document.createElement('div');
      box.className = 'apps-warning'; box.setAttribute('role', 'alertdialog'); box.setAttribute('aria-label', 'Apps 진입 경고');
      box.style.cssText = 'position:fixed;z-index:2147483000;left:' + r.left + 'px;top:' + r.top + 'px;width:' + r.width + 'px;height:' + r.height + 'px;display:flex;align-items:center;justify-content:center;background:rgba(0,0,0,.55)';
      const card = document.createElement('div');
      card.style.cssText = 'width:min(86%,560px);background:#1d2731;color:#fff;border-radius:14px;padding:22px 24px;font-size:16px;line-height:1.55;box-shadow:0 12px 40px rgba(0,0,0,.5)';
      card.innerHTML = '<b style="display:block;font-size:19px;margin-bottom:10px">Apps로 들어가는 방법이 없어집니다</b>' +
        '<p style="margin:0 0 6px">Apps가 없으면 NEMESIS에 진입할 수 없습니다.</p>' +
        '<p style="margin:0 0 18px">이후에는 홈 화면 우측 하단의 미디어 영역을 길게 눌러 테마 설정에 들어갈 수 있습니다.</p>' +
        '<div style="display:flex;gap:10px;justify-content:flex-end"><button type="button" data-a="cancel" style="min-width:96px;min-height:42px;border-radius:10px;border:0;background:#485969;color:#fff;font-size:15px">취소</button>' +
        '<button type="button" data-a="ok" style="min-width:96px;min-height:42px;border-radius:10px;border:0;background:#3d8bea;color:#fff;font-size:15px">변경</button></div>';
      card.onclick = e => { const a = e.target.dataset && e.target.dataset.a; if (!a) return; if (a === 'cancel') restore(); else kept = read(); close(); };
      box.append(card); document.body.append(box);
    };
    const changed = () => {
      if (quiet) return;
      const had = kept.swipe === 'apps' || (kept.right && kept.target === 'Apps');
      if (had && !hasApps()) warn(); else kept = read();
    };
    for (const node of [swipe, right, target]) node.addEventListener('change', changed);
    // 미디어 영역 길게 누르기 → 테마 설정
    let timer = 0, start = null;
    const cancel = () => { clearTimeout(timer); timer = 0; start = null; };
    media.addEventListener('pointerdown', e => {
      if (!e.isPrimary || e.button !== 0) return;
      start = { x: e.clientX, y: e.clientY };
      timer = setTimeout(() => { timer = 0; start = null; media.dataset.longPressed = '1'; if (typeof openVehicleSettings === 'function') openVehicleSettings(); }, 600);
    });
    media.addEventListener('pointermove', e => { if (start && Math.hypot(e.clientX - start.x, e.clientY - start.y) > 12) cancel(); });
    for (const type of ['pointerup', 'pointercancel', 'pointerleave']) media.addEventListener(type, cancel);
    media.addEventListener('click', e => { if (media.dataset.longPressed) { delete media.dataset.longPressed; e.stopPropagation(); e.preventDefault(); } }, true);
    media.title = '길게 누르면 테마 설정이 열립니다.';
  };
  init(0);
})();
