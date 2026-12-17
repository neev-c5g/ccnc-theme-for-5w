// Mirror the simulator's rendered layers in an isolated tree so form IDs and
// widget controls in the preview cannot interact with the running map.
function createSettingsPreview(dialog, screen) {
  const body = dialog.querySelector('.settings-body');
  const preview = document.createElement('section');
  preview.className = 'settings-preview';
  preview.innerHTML = '<div class="preview-heading"><h3>미리보기</h3></div><div class="preview-frame" role="img" aria-label="설정 미리보기"></div>';
  preview.hidden = true;
  body.append(preview);

  const picker=body.querySelector('.widget-fields select');
  picker.closest('label').hidden=true;
  const nav=document.createElement('div');
  nav.className='preview-pager';
  nav.innerHTML='<button type="button" aria-label="이전 위젯">‹</button><span aria-live="polite"></span><button type="button" aria-label="다음 위젯">›</button>';
  preview.querySelector('.preview-heading').append(nav);
  const frame = preview.querySelector('.preview-frame');
  const root = frame.attachShadow({mode:'open'});
  for (const style of document.querySelectorAll('head style,head link[rel=stylesheet]')) root.append(style.cloneNode(true));
  const stage = document.createElement('main');
  stage.style.cssText='position:absolute;top:50%;left:50%;max-width:none;margin:0;transform-origin:center;pointer-events:none';
  stage.inert=true;
  const scene=document.createElement('div');
  stage.append(scene);root.append(stage);
  const panel=screen.querySelector('.split-preview');
  const rail=screen.querySelector('.side-shortcuts');
  const enabled=body.querySelector('#rail-enabled');
  const style=document.createElement('style');
  style.textContent='.screen,.screen.light{background:transparent}.screen::before,.screen::after{display:none!important}';
  root.append(style);
  const empty=document.createElement('span');
  empty.style.cssText='position:absolute;inset:0;display:grid;place-items:center;color:inherit';
  root.append(empty);
  let selected='',pending=0,displayTab=false;
  const copied=new WeakSet(document.querySelectorAll('head style'));
  window.simPreviewRefresh=()=>{pending=0;refresh();};
  const warmer=body.querySelector('[name=warmerDisplay]');
  let showWarmer=false;
  warmer.addEventListener('change',()=>{showWarmer=true;refresh()});
  function move(delta){
    showWarmer=false;
    const pages=panel.previewPages();
    if(pages.length<2)return;
    const index=pages.findIndex(page=>page.id===selected);
    selected=pages[(index+delta+pages.length)%pages.length].id;
    refresh();
  }
  nav.firstElementChild.onclick=()=>move(-1);
  nav.lastElementChild.onclick=()=>move(1);
  function paint(){
    pending=0;
    if(!dialog.open||preview.hidden||!frame.clientWidth)return;
    const pages=panel.previewPages();
    if(!pages.some(page=>page.id===selected)){
      selected=pages.find(page=>page.id===picker.value)?.id||pages[0]?.id||'';
    }
    nav.querySelector('span').textContent=pages.find(page=>page.id===selected)?.name||'위젯 없음';
    const panelClosed=displayTab&&!body.querySelector('[name=openPanel]').checked;
    const inactive=screen.classList.contains('split-inactive');
    const mode=displayTab&&showWarmer?warmer.value:'';
    const popup=mode==='stock'||mode==='popup';
    const showWidget=window.simPreviewOnly!=='rail'&&(mode?mode==='split'&&!inactive:Boolean(selected)&&!panelClosed&&!inactive);
    nav.hidden=panelClosed||Boolean(mode)||window.simPreviewOnly==='rail';
    nav.firstElementChild.disabled=nav.lastElementChild.disabled=pages.length<2;
    // 탭별 미리보기(2026-12-17): window.simPreviewOnly = 'widget'(위젯만) | 'rail'(공조바만) | ''(둘 다)
    const hasRail=window.simPreviewOnly!=='widget'&&!inactive&&!mode&&enabled.checked&&(!panelClosed||!rail.hidden)&&[...rail.children].some(el=>!el.hidden);
    scene.replaceChildren();
    empty.textContent=showWidget||hasRail||popup?'':inactive?'커스텀 분할화면 사용 안 함':panelClosed?'오른쪽 패널 닫힘':'사용 중인 항목 없음';
    if(!showWidget&&!hasRail&&!popup)return;
    const width=screen.clientWidth;
    stage.style.width=width+'px';
    scene.className=screen.className;
    scene.style.cssText=screen.style.cssText;
    scene.classList.toggle('has-shortcut-rail',hasRail);
    if(popup){
      const layer=screen.querySelector('#warmerLayer').cloneNode(true);layer.hidden=false;
      layer.querySelector('.climate-dialog').hidden=mode==='stock';layer.querySelector('.stock-warmer').hidden=mode!=='stock';
      scene.classList.remove('split-visible','has-shortcut-rail');scene.append(layer);
    }
    if(showWidget){
      const card=panel.cloneNode(false);
      const shadow=card.attachShadow({mode:'open'});
      for(const child of panel.shadowRoot.children)shadow.append(child.cloneNode(true));
      panel.drawPreview(card,mode==='split'?'warmer':selected,mode==='split');
      card.hidden=false;
      scene.append(card);
    }
    // 알림 미리보기: 화면에 떠 있는 알림을 위젯 위에 같이 그림
    const live=screen.querySelector('.stock-notice-region');
    if(window.simPreviewNotice&&showWidget&&live&&!live.hidden){
      for(const st of document.querySelectorAll('head style'))if(!copied.has(st)){copied.add(st);root.insertBefore(st.cloneNode(true),stage);}
      scene.append(live.cloneNode(true));
    }
    if(hasRail){
      const bar=rail.cloneNode(true);
      bar.hidden=false;bar.style.removeProperty('transform');
      scene.append(bar);
    }
    stage.style.transformOrigin='top left';
    stage.style.transform='none';
    const origin=stage.getBoundingClientRect();
    const objects=popup?[scene.querySelector(mode==='stock'?'.stock-warmer':'.climate-dialog')]:[...scene.children];
    const rects=objects.map(el=>el.getBoundingClientRect());
    const left=Math.min(...rects.map(r=>r.left)),right=Math.max(...rects.map(r=>r.right));
    const top=Math.min(...rects.map(r=>r.top)),bottom=Math.max(...rects.map(r=>r.bottom));
    // Keep a fixed-height vehicle viewport on the display tab so the reserved
    // bottom-bar space remains visible when the panel height changes.
    const base=showWidget?origin.top:top;
    const height=showWidget?screen.clientHeight:bottom-top;
    const scale=Math.min((frame.clientWidth-8)/(showWidget?width/3:right-left),(frame.clientHeight-8)/height);
    stage.style.transform='scale('+scale+') translate('+(origin.left-(left+right)/2)+'px,'+(origin.top-base-height/2)+'px)';
  }
  function refresh(){
    if(dialog.open&&!preview.hidden&&!pending)pending=requestAnimationFrame(paint);
  }
  const changes=new MutationObserver(refresh);
  for(const node of [panel.shadowRoot,rail])changes.observe(node,{subtree:true,attributes:true,childList:true,characterData:true});
  for(const node of [panel,screen,dialog])changes.observe(node,{attributes:true});
  enabled.addEventListener('change',refresh);
  new ResizeObserver(refresh).observe(frame);
  return key=>{

    displayTab=key==='display';showWarmer=false;
    preview.hidden=!displayTab&&key!=='widgets'&&key!=='climate';
    body.classList.toggle('with-preview',!preview.hidden);

    refresh();
  };
}
