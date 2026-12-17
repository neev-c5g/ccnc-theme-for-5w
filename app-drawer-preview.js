// Pleos 앱 서랍 편집(테마 1.0.7과 같은 동작): 앱을 길게 누르면 편집 모드, 끌어서 순서를 바꾸고 '완료'로 끝냄.
(()=>{
  const list=document.querySelector('#appList');const sheet=list?.closest('.sheet');
  if(!list||!sheet)return;
  const KEY='ccnc-simulator-app-order';
  const restore=()=>{const saved=(localStorage.getItem(KEY)||'').split('\n');
    saved.forEach(name=>{const b=[...list.children].find(x=>x.dataset.app===name);if(b)list.append(b);});};
  const save=()=>localStorage.setItem(KEY,apps().map(b=>b.dataset.app).join('\n'));
  // Pleos에서는 순정 앱들을 예시로 채워 5×2 페이지 넘김을 보여 줌(누르면 서랍만 닫힘)
  // 실제 서랍에는 사용자 설치 앱만 나옴: 차에 설치된 이 프로젝트 앱들을 예시로 채움(누르면 서랍만 닫힘)
  const DEMO=[['NEMESIS','blocks'],['HMG-API','code'],['택시미터기','car'],['사운드 스테이지','bars'],['e-ASD','sound'],['무선 ADB','terminal'],['Precondition','thermo']];
  // 테마 1.0.7 AppSlotSheet.PleosIcon과 같은 그림(24칸 격자, 흰 그림, 세로 그라데이션)
  const ICON={gear:['#8a93a3','#586172'],split:['#36d1c4','#0f9f93'],blocks:['#8c7bff','#5a45e6'],code:['#5cc0ff','#1f7fe6'],car:['#ffd54d','#f2a900'],sound:['#ff7ab8','#e33a8c'],bars:['#ffa24d','#f0661f'],terminal:['#59e08a','#1fae5a'],thermo:['#b6e35a','#6fb52a'],music:['#ff8a5c','#f0513a']};
  const S='stroke="#fff" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" fill="none"',F='fill="#fff"';
  const GLYPH={
    gear:`<circle cx="12" cy="12" r="6.2" ${S}/><circle cx="12" cy="12" r="2.2" ${F}/>`+[0,1,2,3,4,5,6,7].map(i=>{const a=Math.PI*i/4,c=Math.cos(a),s=Math.sin(a);return `<line x1="${12+c*8}" y1="${12+s*8}" x2="${12+c*10.2}" y2="${12+s*10.2}" ${S}/>`}).join(''),
    split:`<rect x="3" y="5" width="8" height="14" rx="2" ${S}/><rect x="13" y="5" width="8" height="14" rx="2" ${F}/>`,
    blocks:`<rect x="3" y="3" width="8" height="8" rx="2" ${F}/><rect x="13" y="3" width="8" height="8" rx="2" ${F}/><rect x="3" y="13" width="8" height="8" rx="2" ${F}/><rect x="14" y="14" width="6" height="6" rx="1.5" ${S}/>`,
    code:`<path d="M8 6L2.5 12L8 18M16 6L21.5 12L16 18M13.5 4.5L10.5 19.5" ${S}/>`,
    car:`<path d="M5 11L7.5 6H16.5L19 11" ${S}/><rect x="3" y="10" width="18" height="7" rx="2.5" ${F}/><rect x="5" y="16" width="4" height="4" rx="1.2" ${F}/><rect x="15" y="16" width="4" height="4" rx="1.2" ${F}/><circle cx="7" cy="13.5" r="1.4" fill="BOTTOM"/><circle cx="17" cy="13.5" r="1.4" fill="BOTTOM"/>`,
    sound:`<path d="M3 9.5H7L12 5V19L7 14.5H3Z" ${F}/><path d="M16.57 8.94A4 4 0 0 1 16.57 15.06M20.5 6.64A7 7 0 0 1 20.5 17.36" ${S}/>`,
    bars:`<path d="M4 10V18M9.3 5V18M14.6 8V18M19.9 13V18" stroke="#fff" stroke-width="3" stroke-linecap="round"/><path d="M2 21H22" ${S}/>`,
    thermo:`<rect x="9.5" y="2.5" width="5" height="13" rx="2.5" ${S}/><circle cx="12" cy="17.5" r="4" ${F}/><path d="M12 8V16M17.5 5H20M17.5 8.5H20" ${S}/>`,
    terminal:`<rect x="2.5" y="4.5" width="19" height="15" rx="2.5" ${S}/><path d="M7 9.5L10 12L7 14.5M12.5 15H17" ${S}/>`,
    music:`<path d="M9 17V5L19 3V15" ${S}/><circle cx="6.5" cy="17" r="2.5" ${F}/><circle cx="16.5" cy="15" r="2.5" ${F}/>`
  };
  const iconUrl=k=>{const [t,b]=ICON[k];const svg=`<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 40 40"><defs><linearGradient id="g" x2="0" y2="1"><stop offset="0" stop-color="${t}"/><stop offset="1" stop-color="${b}"/></linearGradient></defs><rect width="40" height="40" fill="url(#g)"/><g transform="translate(8 8) scale(1)">${GLYPH[k].replaceAll('BOTTOM',b)}</g></svg>`;return 'url("data:image/svg+xml,'+encodeURIComponent(svg)+'")';};
  const SIM={미디어:'music',설정:'split',테마:'gear'};
  for(const b of list.children){const k=SIM[b.dataset.app];if(k)b.style.setProperty('--pleos-icon',iconUrl(k));}
  for(const [name,glyph] of DEMO){const b=document.createElement('button');b.dataset.app=name;b.dataset.demo='';b.style.setProperty('--pleos-icon',iconUrl(glyph));b.textContent=name;list.append(b);}
  const pleos=()=>document.querySelector('.screen')?.classList.contains('drawer-pleos');
  const PER=10,COLS=5;
  const dots=document.createElement('div');dots.className='drawer-dots';list.after(dots);
  const apps=()=>[...list.children].filter(b=>!b.classList.contains('drawer-ghost'));
  let page=0;
  // 페이지 c열 r행 → 격자 위치. 테두리·배경은 서랍 패널에 있고 안쪽 #appList만 옆으로 넘어감.
  const layout=()=>{
    const on=pleos();const items=apps();
    items.forEach((b,i)=>{const p=Math.floor(i/PER),k=i%PER;
      b.style.gridColumn=on?String(p*COLS+k%COLS+1):'';b.style.gridRow=on?String(Math.floor(k/COLS)+1):'';
      // 덜 찬 줄은 가운데로(테마 1.0.8과 같음)
      const rowStart=i-k%COLS,inRow=Math.min(COLS,items.length-rowStart);
      b.style.translate=on&&inRow<COLS?`${(COLS-inRow)*50}% 0`:'';});
    const pages=Math.max(1,Math.ceil(items.length/PER));
    list.style.gridTemplateColumns=on?`repeat(${pages*COLS},calc(100% / ${COLS}))`:'';
    dots.innerHTML=on&&pages>1?Array.from({length:pages},(_,i)=>`<i class="${i===page?'on':''}"></i>`).join(''):'';
    if(page>=pages)page=pages-1;
  };
  const go=(p,smooth=true)=>{const pages=Math.max(1,Math.ceil(apps().length/PER));page=Math.max(0,Math.min(pages-1,p));
    list.scrollTo({left:page*list.clientWidth,behavior:smooth?'smooth':'auto'});layout();};
  new MutationObserver(()=>{layout();if(sheet.hidden)go(0,false);}).observe(sheet,{attributes:true,attributeFilter:['hidden','class']});
  new MutationObserver(layout).observe(document.querySelector('.screen'),{attributes:true,attributeFilter:['class']});
  list.addEventListener('click',e=>{const b=e.target.closest('button[data-demo]');if(b&&!sheet.classList.contains('drawer-editing')){e.stopImmediatePropagation();showPanel('');}},true);
  layout();
  const done=document.createElement('button');done.type='button';done.className='drawer-done';done.textContent='완료';done.hidden=true;sheet.append(done);
  const setEditing=on=>{sheet.classList.toggle('drawer-editing',on);done.hidden=!on;};
  done.onclick=e=>{e.stopPropagation();setEditing(false);};
  let timer=null,held=null,moved=false,ghost=null,swipe=null,edgeTimer=null;
  const place=e=>{if(!ghost)return;const r=list.getBoundingClientRect();ghost.style.left=(e.clientX-r.left+list.scrollLeft)+'px';ghost.style.top=(e.clientY-r.top)+'px';};
  list.addEventListener('pointerdown',e=>{
    const b=e.target.closest('button');if(!b||!document.querySelector('.screen')?.classList.contains('drawer-pleos'))return;
    moved=false;clearTimeout(timer);swipe={x:e.clientX,y:e.clientY,start:list.scrollLeft,active:false};try{list.setPointerCapture(e.pointerId);}catch{}
    timer=setTimeout(()=>{setEditing(true);held=b;b.classList.add('drawer-held');try{list.setPointerCapture(e.pointerId);}catch{}
      // 끌리는 앱이 손가락을 따라 움직임
      ghost=b.cloneNode(true);ghost.className='drawer-ghost';const r=b.getBoundingClientRect();ghost.style.width=r.width+'px';ghost.style.height=r.height+'px';
      list.append(ghost);place(e);},500);
  });
  list.addEventListener('pointermove',e=>{
    if(!held&&swipe){const dx=e.clientX-swipe.x;
      if(!swipe.active&&Math.abs(dx)>8&&Math.abs(dx)>Math.abs(e.clientY-swipe.y)){swipe.active=true;clearTimeout(timer);}
      if(swipe.active)list.scrollLeft=swipe.start-dx;return;}
    if(!held)return;moved=true;place(e);
    // 왼쪽·오른쪽 끝에 잠시 대고 있으면 옆 페이지로
    const r=list.getBoundingClientRect(),dir=e.clientX<r.left+30?-1:e.clientX>r.right-30?1:0;
    if(dir!==(edgeTimer?.dir||0)){clearTimeout(edgeTimer?.id);edgeTimer=dir?{dir,id:setTimeout(()=>{const items=apps();const target=Math.max(0,Math.min(items.length-1,dir>0?(page+1)*PER:page*PER-1));
      if(target!==items.indexOf(held)&&items[target]){if(dir>0)items[target].after(held);else items[target].before(held);}go(page+dir);edgeTimer=null;},650)}:null;}
    const over=document.elementFromPoint(e.clientX,e.clientY)?.closest('#appList button');
    if(over&&over!==held){const items=[...list.children].filter(x=>x!==ghost);
      if(items.indexOf(over)>items.indexOf(held))over.after(held);else over.before(held);layout();}
  });
  const end=e=>{clearTimeout(timer);clearTimeout(edgeTimer?.id);edgeTimer=null;ghost?.remove();ghost=null;
    if(swipe?.active){const dx=e.clientX-swipe.x;go(page+(Math.abs(dx)>list.clientWidth/8?(dx<0?1:-1):0));list.addEventListener('click',x=>{x.stopImmediatePropagation();x.preventDefault();},{capture:true,once:true});}swipe=null;if(held){held.classList.remove('drawer-held');held=null;save();layout();}};
  list.addEventListener('pointerup',end);list.addEventListener('pointercancel',end);
  // 편집 중에는 눌러도 앱이 열리지 않음
  list.addEventListener('click',e=>{if(sheet.classList.contains('drawer-editing')){e.stopImmediatePropagation();e.preventDefault();}},true);
  new MutationObserver(()=>{if(sheet.hidden)setEditing(false);}).observe(sheet,{attributes:true,attributeFilter:['hidden']});
})();
