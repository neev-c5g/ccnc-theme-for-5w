const openVehicleSettings = (() => {
  const screen = document.querySelector('.screen');
  const dialog = document.createElement('dialog');
  dialog.className = 'vehicle-settings';
  dialog.setAttribute('aria-labelledby', 'settings-title');
  dialog.innerHTML = '<div class="settings-heading"><h2 id="settings-title">New Gen Theme 설정</h2><button type="button" autofocus>닫기</button></div><div class="settings-body"></div>';
  const toolbar = document.querySelector('.test-toolbar');
  const deck = document.querySelector('.control-deck');
  const warmerMode = toolbar.querySelector('[name=warmerDisplay]')?.closest('label');
  if (warmerMode) deck.querySelector('.fields').append(warmerMode);
  const source=deck.querySelector('[name=source]').closest('label');
  source.querySelector('select').setAttribute('form','split-controls');
  toolbar.firstElementChild.append(source);
  const app=document.createElement('button');
  app.id='split-settings-app';app.type='button';app.textContent='New Gen Theme 설정';app.onclick=()=>dialog.open?dialog.close():show();
  toolbar.append(app);
  screen.after(toolbar);
  dialog.querySelector('.settings-body').append(deck);
  deck.querySelector('h2').textContent='화면 설정';
  const rail=deck.querySelector('.shortcut-editor');
  deck.append(rail);
  const mapping=deck.querySelector('.mapping');
  mapping.open=true;
  mapping.querySelector('summary').hidden=true;
  const tabs=[
    ['display','화면',deck.querySelector('form')],
    ['widgets','위젯',deck.querySelector('.widget-manager')],
    ['climate','공조바 구성',rail],
    ['buttons','버튼 설정',mapping]
  ];
  const tabList=document.createElement('div');
  tabList.className='settings-tabs';
  tabList.setAttribute('role','tablist');
  tabList.setAttribute('aria-label','설정 분류');
  dialog.querySelector('.settings-heading').after(tabList);
  const previewTab=createSettingsPreview(dialog,screen);
  function selectTab(key,focus=false){
    for(const [id,,panel] of tabs){
      const active=id===key,tab=tabList.querySelector('#tab-'+id);
      tab.setAttribute('aria-selected',String(active));tab.tabIndex=active?0:-1;
      panel.hidden=!active;
      if(active&&focus)tab.focus();
    }
    previewTab(key);
    dialog.querySelector('.settings-body').scrollTop=0;
  }
  tabs.forEach(([id,label,panel],index)=>{
    const tab=document.createElement('button');
    tab.type='button';tab.id='tab-'+id;tab.textContent=label;
    const panelId=panel.id||'settings-'+id;
    panel.id=panelId;panel.setAttribute('role','tabpanel');
    panel.setAttribute('aria-labelledby',tab.id);
    tab.setAttribute('role','tab');tab.setAttribute('aria-controls',panelId);
    tab.onclick=()=>selectTab(id);
    tab.onkeydown=e=>{
      const next={ArrowRight:(index+1)%tabs.length,ArrowLeft:(index+tabs.length-1)%tabs.length,Home:0,End:tabs.length-1}[e.key];
      if(next!==undefined){e.preventDefault();const visible=tabs.filter(([key])=>!tabList.querySelector('#tab-'+key).hidden);const pos=visible.findIndex(([key])=>key===id);const dest=e.key==='Home'?0:e.key==='End'?visible.length-1:(pos+(e.key==='ArrowRight'?1:-1)+visible.length)%visible.length;selectTab(visible[dest][0],true);}
    };
    tabList.append(tab);
  });
  selectTab('display');
  screen.append(dialog);
  function place() {
    const r = screen.getBoundingClientRect();
    for (const [name,value] of Object.entries({top:r.top,left:r.left,width:r.width,height:r.height})) {
      dialog.style.setProperty('--screen-'+name,value+'px');
    }
  }
  const themePreview=document.createElement('section');
  themePreview.className='theme-bar-preview';themePreview.hidden=true;
  const caption=document.createElement('h3');caption.textContent='하단바 미리보기';
  const frame=document.createElement('div');frame.className='theme-bar-frame';
  themePreview.append(caption,frame);dialog.append(themePreview);
  const previewRoot=frame.attachShadow({mode:'open'});
  for(const style of document.querySelectorAll('head style,head link[rel=stylesheet]'))previewRoot.append(style.cloneNode(true));
  const previewStyles=document.createElement('style');
  previewStyles.textContent='.screen{height:100%;width:100%;aspect-ratio:auto;border:0;border-radius:0;background:none;--footer-height:100%}.screen::before,.screen::after{display:none}.screen>footer,.screen>.volume-preview{height:100%}';
  previewRoot.append(previewStyles);
  const sample=document.createElement('div');sample.inert=true;previewRoot.append(sample);
  const sampleVolume=screen.querySelector(':scope > .volume-preview').cloneNode(true);
  let volumeTimer;
  function refreshThemePreview(){
    if(themePreview.hidden)return;
    sample.className=screen.className;
    sample.classList.remove('has-shortcut-rail','without-theme','split-visible');
    sample.style.cssText=screen.style.cssText;
    sample.replaceChildren(screen.querySelector(':scope > footer').cloneNode(true),sampleVolume);
  }
  for(const event of ['input','change','click'])dialog.addEventListener(event,()=>queueMicrotask(refreshThemePreview));
  new MutationObserver(refreshThemePreview).observe(screen,{attributes:true,attributeFilter:['class','style']});
  const volume=document.createElement('button');
  volume.type='button';volume.textContent='볼륨창 미리보기';volume.onclick=()=>{
    clearTimeout(volumeTimer);sampleVolume.hidden=false;
    volumeTimer=setTimeout(()=>{sampleVolume.hidden=true},2000);
  };
  dialog.querySelector('.settings-heading button').before(volume);
  const connection=document.createElement('div');
  connection.className='connection-status';connection.setAttribute('role','status');
  dialog.querySelector('.settings-heading').after(connection);
  function refreshConnection(){
    const split=!screen.classList.contains('without-split')&&deck.querySelector('[name=panelActive]').checked;
    const rail=split&&deck.querySelector('#rail-enabled').checked;
    connection.textContent='분할화면 위젯 '+(split?'연결됨':'미연결')+'　·　공조바 '+(rail?'연결됨':'미연결');
  }
  document.addEventListener('change',refreshConnection);
  function show(additional=false) {
    dialog.querySelector("h2").textContent=additional===true?"ccNC 테마 설정":"New Gen Theme 설정";
    dialog.classList.toggle('theme-config',additional===true);
    themePreview.hidden=additional!==true;
    clearTimeout(volumeTimer);sampleVolume.hidden=true;refreshThemePreview();
    volume.hidden=additional!==true;
    connection.hidden=additional!==true;refreshConnection();
    tabList.hidden=additional===true;
    const buttonTab=tabList.querySelector('#tab-buttons');
    buttonTab.hidden=true;
    selectTab(additional===true?'buttons':'display');
    if (!dialog.open) {place();dialog.show();app.setAttribute("aria-pressed","true");}
  }
  new ResizeObserver(place).observe(screen);
  window.addEventListener('scroll',place,{passive:true});

  dialog.querySelector('.settings-heading button:last-child').onclick = () => dialog.close();
  dialog.style.zIndex='40';
  dialog.addEventListener('close',()=>{themePreview.hidden=true;clearTimeout(volumeTimer);app.setAttribute('aria-pressed','false')});
  dialog.addEventListener('keydown',e=>{if(e.key==='Escape')dialog.close();e.stopPropagation()});
  for (const type of ['pointerdown','pointerup']) dialog.addEventListener(type,e=>e.stopPropagation());

  const themeApp=document.createElement('button');
  themeApp.id='theme-settings-app';themeApp.type='button';themeApp.textContent='ccNC 테마 설정';
  themeApp.onclick=()=>show(true);toolbar.append(themeApp);
  const form=deck.querySelector('form');
  const active=form.elements.panelActive;
  function syncActive(){screen.classList.toggle('split-inactive',!active.checked)}
  active.addEventListener('change',syncActive);syncActive();
  const savedNames=['panelActive','source','rounded','bottom','openPanel'];
  const key='ccnc-display-preferences-v1';
  try {
    const saved=JSON.parse(localStorage.getItem(key)||'{}');
    for(const name of savedNames){
      const field=form.elements[name], value=saved[name];
      if(field.type==='checkbox' && typeof value==='boolean')field.checked=value;
      else if(field.options && [...field.options].some(o=>o.value===value))field.value=value;
      else continue;
      field.dispatchEvent(new Event('change',{bubbles:true}));
    }
    if(saved.light===true)document.querySelector('#theme').click();
  }catch{}
  function save(){
    const values={light:screen.classList.contains('light')};
    for(const name of savedNames){
      const field=form.elements[name];
      values[name]=field.type==='checkbox'?field.checked:field.value;
    }
    try{localStorage.setItem(key,JSON.stringify(values))}catch{}
  }
  form.addEventListener('change',save);
  source.querySelector('select').addEventListener('change',save);
  document.querySelector('#theme').addEventListener('click',save);
  setupPaletteSettings(screen,toolbar,form,mapping);
  return show;
})();
