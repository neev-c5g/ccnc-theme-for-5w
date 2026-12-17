(() => {
  const screen = document.querySelector('.screen');
  const panel = screen?.querySelector('.split-preview');
  const controls = document.querySelector('.test-toolbar .control-group[aria-label="동작 테스트"]');
  if (!screen || !panel?.shadowRoot || !controls) return;
  const notice = document.createElement('aside');
  notice.className = 'air-clean-notice';
  notice.setAttribute('role', 'status');
  notice.hidden = true;
  notice.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true"></svg><span></span>';
  const glyphs={
    bluetooth:'<path d="M11 2l6 5-5 5 5 5-6 5v-8l-4 4-1.4-1.4 4.6-4.6-4.6-4.6L7 6l4 4V2zm2 4.1v4.1L15 8l-2-1.9zm0 7.7v4.1l2-2.1-2-2z"/>',
    air:'<circle cx="8" cy="9" r="4"/><circle cx="17" cy="11" r="2"/><circle cx="13" cy="17" r="3"/>'
  };
  screen.append(notice);
  let endTimer = null, closeTimer = null;
  function remove() {
    clearTimeout(endTimer);clearTimeout(closeTimer);
    endTimer = closeTimer = null;
    notice.hidden = true;notice.classList.remove('leaving');
  }
  function priorityVisible() {
    const voice = screen.querySelector('.voice-preview');
    return (voice && !voice.hidden) || panel.shadowRoot.querySelector('#widget')?.dataset.page === 'phone';
  }
  function show(message,icon) {
    remove();
    if(priorityVisible())return;
    notice.style.cssText=panel.style.cssText;
    notice.style.zIndex='9';
    notice.style.borderRadius=document.querySelector('#split-controls').elements.rounded.checked?'22px':'0';
    notice.querySelector('svg').innerHTML=glyphs[icon];
    notice.querySelector('span').textContent=message;
    notice.hidden=false;
    endTimer=setTimeout(()=>{notice.classList.add('leaving');closeTimer=setTimeout(remove,220);},4750);
  }
  for (const [text,message,icon] of [
    ['블루투스 연결 알림','블루투스 오디오가 연결되었습니다.','bluetooth'],
    ['블루투스 해제 알림','블루투스 오디오 연결이 해제되었습니다.','bluetooth'],
    ['지능형 공기 순환 알림','지능형 공기 순환이 시작됩니다.','air'],
    ['터널 진입 알림','터널에 진입하여 외부 공기를 차단합니다.','air']
  ]) {
    const button=document.createElement('button');button.type='button';button.textContent=text;
    button.addEventListener('click',()=>show(message,icon));controls.append(button);
  }
  const observer=new MutationObserver(()=>{if(!notice.hidden&&priorityVisible())remove();});
  const voice=screen.querySelector('.voice-preview');
  if(voice)observer.observe(voice,{attributes:true,attributeFilter:['hidden']});
  const widget=panel.shadowRoot.querySelector('#widget');
  if(widget)observer.observe(widget,{attributes:true,attributeFilter:['data-page']});
})();
