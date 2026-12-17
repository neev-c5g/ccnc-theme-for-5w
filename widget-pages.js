(() => {
  const form = document.querySelector('#split-controls');
  const panel = document.querySelector('.split-preview');
  const root = panel.shadowRoot;
  const widget = root.querySelector('#widget');
  form.querySelector('.widget-fields').insertAdjacentHTML('afterbegin','<label>위젯 <select name="widget"><option value="clock">시계</option><option value="taxi">택시미터기</option><option value="warmer">열선 / 통풍</option><option value="voice">음성 답변</option><option value="weather">날씨</option><option value="calendar">일정</option><option value="ev">주행 가능 거리</option><option value="power">전력 소비량</option><option value="sports">스포츠</option><option value="compass">나침반</option><option value="frame">디지털 액자</option><option value="easd">e-ASD 주행음</option><option selected value="media">미디어</option></select></label>');
  root.querySelector('style').textContent += `
    #widget::after{display:none}.demoPage[hidden],#widget>[hidden]{display:none!important}
    .demoPage{height:100%;box-sizing:border-box;padding:32px;display:flex;flex-direction:column;justify-content:center}
    .demoPage.voice{justify-content:flex-start;gap:8px;padding:26px 30px;text-align:left}.va-title{font-size:26px;font-weight:700}.va-sub,.va-foot{font-size:16px;opacity:.66}
    .va-weather{display:flex;align-items:center;gap:18px;margin:14px 0 4px}.va-weather .va-icon{font-size:64px;line-height:1}.va-weather strong{font-size:64px;font-weight:600}.va-weather span{font-size:20px;line-height:1.4}.va-weather small{font-size:15px;opacity:.7}
    .va-body{font-size:19px;line-height:1.45;margin:6px 0 0;flex:1}.va-foot{margin-top:auto}
    .demoPage.clock{align-items:center;gap:14px;font-size:26px}.clock svg{width:330px;height:330px}.clock time{font-size:84px}
    .taxi .top{display:flex;align-items:center;justify-content:space-between}.taxi .horse{background-image:url(./split-assets/taxi-horse.png);width:195px;height:145px;background-size:400% 200%;align-self:center}
    .demoPage.taxi{justify-content:space-between}.taxi .fare{text-align:center;font-size:66px}.taxi .stats,.demoActions{display:flex;justify-content:space-around;gap:12px;text-align:center}
    .demoActions span,.openApp{padding:18px;border-radius:8px;background:#77899044}.demoActions span{flex:1;font-size:26px}.taxi .status{color:#39708c}
    .demoPage.phone{gap:36px}.contact{display:flex;align-items:center;gap:26px;border-bottom:1px solid #8888;padding-bottom:38px;font-size:40px}.contact small{font-size:24px;display:block}.contact svg{width:116px}.phone .end{background:#ab535e;color:white}.phone .appLink{position:absolute;right:25px;top:25px;border:1px solid #888;border-radius:10px;padding:12px}
    .demoDots[hidden]{display:none}.demoDots{opacity:0;transition:opacity .4s}.demoDots.show{opacity:1;transition:opacity .15s}.demoDots{position:absolute;left:6px;top:50%;transform:translateY(-50%);display:grid;gap:13px}.demoDots i{width:6px;height:6px;border-radius:50%;background:#879698}.demoDots .current{background:#3681a7}
    :host(:not([night])) #widget{background:var(--widget-background,#45545f);color:var(--widget-ink,#f5f6f4)}
    :host(:not([night])) #widget.off .now::before,:host(:not([night])) #widget .projection-mark{background:#d5dce0}
    :host([night]) #widget{background:var(--widget-background,#20242b);color:var(--widget-ink,#fff)}
    :host([pleos]) #widget{background:#fff!important;color:#141414!important}:host([pleos][night]) #widget{background:#131417!important;color:#f4f5f8!important}
    .demoPage.clock{color:var(--widget-ink,#d5dce0)}.demoPage.clock circle{fill:#30383c}
    :host([night]) .demoPage.clock{color:var(--widget-ink,#9ebac0)}:host([night]) .demoPage.clock circle{fill:#424950}
    .demoPage.clock circle:last-child{fill:#f5f6f5}
    .demoPage.taxi{color:var(--widget-ink,#f5f6f4)}.demoPage.taxi .status{color:var(--widget-ink,#a3d5ef)}
    :host([night]) .demoPage.taxi{color:var(--widget-ink,#f1f5f6)}:host([night]) .demoPage.taxi .status{color:var(--widget-ink,#80ceef)}
    #widget{touch-action:none}
    .demoPage.warmer{padding:0;gap:0;justify-content:flex-start}
    .warm-title{height:102px;flex-shrink:0;margin:0 36px;display:flex;align-items:center;justify-content:center;font-size:34px;border-bottom:1px solid #8886}.warm-seats{flex:1;min-height:0;padding:16px 36px;display:grid;grid-template-columns:1fr 1fr;gap:14px;align-content:center;text-align:center;font-size:24px}
    .warm-seats button{width:70%;justify-self:center;min-height:76px;border:0;border-radius:10px;background:#50616d;color:#f5f6f4;font-size:30px;transition:transform .1s,filter .1s;touch-action:manipulation}
    .warm-seats button:active{transform:scale(.96);filter:brightness(.8)}.warm-seats .wheel{grid-column:1/-1;justify-self:center;width:35%}
    .warm-seats [data-seat="1"] svg,.warm-seats [data-seat="3"] svg{transform:scaleX(-1)}.warm-seats svg{width:42px;height:42px;vertical-align:middle}.warm-seats .steps{display:inline-flex;flex-direction:column-reverse;gap:3px;margin-left:15px;vertical-align:middle}.warm-seats i{width:16px;height:5px;background:#82919a;border-radius:2px}.warm-seats .wheel[aria-pressed=true] i,.warm-seats i.on{background:#ffbc88}.warm-seats .cool i.on{background:#8ee2fa}.warm-seats [aria-pressed=true]{color:#ffbc88}.warm-seats .cool[aria-pressed=true]{color:#8ee2fa}
    .demoPage.frame{padding:0;justify-content:center}.demoPage.frame img{width:100%;height:100%;object-fit:cover;display:block}
    .fr-empty{padding:40px;text-align:center;font-size:20px;line-height:1.7;opacity:.85}
    .demoPage.real{justify-content:flex-start;padding:26px 30px 18px;gap:0;text-align:left}
    .rw-title{font-size:26px;font-weight:700;margin-bottom:10px}
    .rw-sub{margin-top:auto;display:flex;justify-content:flex-end;align-items:center;gap:8px;font-size:22px;opacity:.9}
    .rw-sub u{width:10px;height:10px;border-radius:50%;border:1.5px solid currentColor;text-decoration:none}.rw-sub u.on{background:currentColor}
    .cal-month{font-size:24px;font-weight:700;margin:26px 0 10px 8px}
    .cal-grid{display:grid;grid-template-columns:repeat(7,1fr);row-gap:8px;text-align:center;font-size:20px}
    .cal-grid b{font-weight:400;font-size:16px;opacity:.7;margin-bottom:4px}.cal-grid i{font-style:normal;height:36px;line-height:36px}
    .cal-grid .sun{color:#e5534b}.cal-grid .sat{color:#4aa3ff}.cal-grid b.sun,.cal-grid b.sat{opacity:1}
    .cal-grid i.today{justify-self:center;width:36px;border-radius:50%;background:#2f9bff;color:#fff;font-weight:700}
    .pow-big{margin-top:44px;display:flex;align-items:baseline;gap:10px}.pow-big strong{font-size:46px}.pow-big span{font-size:18px;opacity:.75}
    .pow-bar{display:flex;height:22px;border-radius:11px;overflow:hidden;margin:10px 0 16px}
    .pow-row{display:flex;align-items:center;gap:12px;height:52px;font-size:19px}.pow-row i{width:14px;height:14px;border-radius:50%}.pow-row b{flex:1;font-weight:700}.pow-row span{opacity:.7;width:110px;text-align:right}.pow-row em{font-style:normal;font-weight:700;width:64px;text-align:right}
    .wth-now{display:flex;align-items:center;gap:26px;margin:22px 0 14px 8px}.wth-now svg{width:104px;height:72px}.wth-now strong{display:block;font-size:60px;font-weight:700;line-height:1}.wth-now b{display:block;font-size:19px;margin-top:6px}.wth-now span{font-size:16px;opacity:.7}
    .wth-chips{display:flex;gap:10px;margin:4px 0 14px}.wth-chips i{font-style:normal;font-size:15px;padding:5px 12px;border-radius:14px;background:#ffffff1f}
    .wth-hours{display:grid;grid-template-columns:repeat(3,1fr);text-align:center;border-top:1px solid #ffffff2b;padding-top:10px}.wth-hours small{display:block;font-size:14px;opacity:.7}.wth-hours svg{width:44px;height:30px;margin:6px 0 2px}.wth-hours b{font-size:17px}
    .wth-foot{margin-top:auto;display:flex;align-items:center;justify-content:space-between;font-size:15px}.wth-foot>span{opacity:.7}.wth-foot .rw-sub{margin:0}
    :host([pleos]:not([night])) .wth-chips i{background:#0000000f}:host([pleos]:not([night])) .wth-hours{border-color:#00000022}
    .fareNote{text-align:center;font-size:15px;opacity:.8;margin:-2px 0 6px}
    .demoPage.easd{padding:20px 22px 18px}.easd-head strong{display:block;font-size:24px;color:#80ceef}.easd-head small{font-size:16px;opacity:.75}
    .easd-grid{display:grid;grid-template-columns:70px repeat(3,1fr);gap:4px;margin:12px 0 8px;flex:1;align-items:stretch}
    .easd-grid b{display:flex;align-items:center;font-weight:400;font-size:16px;opacity:.75}.easd-grid span{display:flex;align-items:center;justify-content:center;font-size:19px;background:#00000038;cursor:pointer}
    .easd-grid span.on{background:#9acce6;color:#16242c;font-weight:700}
    .easd-actions{display:grid;grid-template-columns:1fr 1fr;gap:4px}.easd-actions span{display:flex;align-items:center;justify-content:center;height:84px;font-size:19px;background:#00000038}
    :host([pleos]:not([night])) .easd-grid span,:host([pleos]:not([night])) .easd-actions span{background:#0000000f}:host([pleos]) .easd-head strong{color:#35a8ed}:host([pleos]) .easd-grid span.on{background:#35a8ed;color:#fff}
    .demoPage.evp{align-items:stretch}.ev-gauge{width:300px;height:288px;align-self:center;margin-top:6px}
    .demoPage.cmp{align-items:stretch}.cmp-dial{width:230px;height:230px;align-self:center;margin-top:-6px}
    .cmp-dir{display:flex;justify-content:center;align-items:baseline;gap:12px;margin-top:8px}.cmp-dir strong{font-size:52px;font-weight:700}.cmp-dir span{font-size:28px;opacity:.75}
    .cmp-info{text-align:center;font-size:19px;opacity:.75;margin-top:6px}.demoPage.cmp .rw-sub{justify-content:center}
    :host([pleos]:not([night])) .cmp-dial circle,:host([pleos]:not([night])) .cmp-dial line{stroke:#141414}:host([pleos]:not([night])) .cmp-dial text{fill:#141414}:host([pleos]:not([night])) .cmp-dial text:last-child{fill:#e5534b}
    /* 1.2.1: the buttons follow the mode and the style, as on the car */
    :host([night]:not([pleos])) .warm-seats button{background:#354651}
    :host([pleos]) .warm-seats button{background:#f0f0f3;color:#1b1e22;border:1px solid #e4e4e8;border-radius:24px}
    :host([pleos]) .warm-seats i{background:#b4b8bf}
    :host([pleos]) .warm-seats .wheel[aria-pressed=true] i,:host([pleos]) .warm-seats i.on{background:#e46a1f}
    :host([pleos]) .warm-seats .cool i.on{background:#1795c4}
    :host([pleos]) .warm-seats [aria-pressed=true]{color:#e46a1f}
    :host([pleos]) .warm-seats .cool[aria-pressed=true]{color:#1795c4}
    :host([pleos][night]) .warm-seats button{background:#313236;color:#f3f5f4;border-color:#444549}
    :host([pleos][night]) .warm-seats i{background:#82919a}
    :host([pleos][night]) .warm-seats .wheel[aria-pressed=true] i,:host([pleos][night]) .warm-seats i.on{background:#ffbc88}
    :host([pleos][night]) .warm-seats .cool i.on{background:#8ee2fa}
    :host([pleos][night]) .warm-seats [aria-pressed=true]{color:#ffbc88}
    :host([pleos][night]) .warm-seats .cool[aria-pressed=true]{color:#8ee2fa}
    .demoPage.card{justify-content:flex-start;padding:22px 28px 18px;text-align:left}.sc-title{font-size:22px;font-weight:700}
    .sc-big{display:flex;align-items:flex-end;gap:6px;margin-top:14px}.sc-big strong{font-size:60px;font-weight:400;line-height:1}.sc-big span{font-size:22px;margin-bottom:6px;opacity:.62}
    .sc-sub{font-size:18px;margin-top:6px;line-height:1.35}.sc-rows{flex:1;min-height:0;margin-top:12px}.sc-rows div{display:flex;gap:12px;padding:7px 0;font-size:17px}
    .sc-rows div span:first-child{flex:1;opacity:.62;white-space:nowrap;overflow:hidden;text-overflow:ellipsis}.sc-foot{font-size:13px;opacity:.62}
  `;
  // 순정 분할 위젯 데이터를 읽어 만든 페이지(실차 1.0.14). 순정 6개는 차에서 데이터가 처음 올 때 한 번만 켜지고,
  // 나침반은 발견될 때 한 번 켜짐. 내용 배치는 앱 StockCards / widget_stock_card.xml과 같음(값은 예시).
  // 차에 실제로 있는 순정 위젯만(앱 매니페스트 기준, 1.2.x): 날씨·일정·주행 가능 거리·전력 소비량·스포츠·디지털 액자
  const stockIds=['weather','calendar','ev','power','sports','frame'];
  const allPages=['clock','taxi','easd','media','warmer','voice',...stockIds,'compass'];
  // 디지털 액자(1.2.1): 마이현대 앱에서 올린 사진을 한 장씩, 왼쪽·오른쪽 절반을 눌러 넘김. 사진이 없으면 순정 안내 문구.
  const framePictures=['./split-assets/nature-art.png','./split-assets/city-sunset.svg','./split-assets/glass-tide.svg'];let frameIndex=0;
  const stockStore='ccnc-stock-received',stockAuto='ccnc-stock-auto-enabled';
  const readList=key=>{try{const v=JSON.parse(localStorage.getItem(key));return Array.isArray(v)?v:[];}catch{return [];}};
  let stockReceived=readList(stockStore);
  // SDK 규격 앱(예제 시계)을 "설치"하면 분할화면이 알아서 찾아 켜고 맨 뒤에 붙임(실차 1.0.10과 같은 규칙).
  const sdkKey='ccnc-sdk-example-installed';
  let sdkInstalled=false;try{sdkInstalled=localStorage.getItem(sdkKey)==='1';}catch(ignored){}
  if(sdkInstalled)allPages.push('sdkclock');
  let labels=allPages.filter(id=>!stockIds.includes(id));
  try{
    const list=JSON.parse(localStorage.getItem('ccnc-widget-order'));
    if(Array.isArray(list)){
      labels=[...new Set(list.filter(id=>allPages.includes(id)))];
      if(!labels.includes('clock'))labels.unshift('clock');
      // 새 내장 위젯(음성 답변, 1.0.14)은 한 번만 자동으로 켜서 맨 뒤에 붙임(실차 자동 인식과 같은 규칙)
      if(!labels.includes('voice')&&localStorage.getItem('ccnc-voice-page-seen')!=='1')labels.push('voice');
      localStorage.setItem('ccnc-voice-page-seen','1');
      if(!labels.includes('compass')&&localStorage.getItem('ccnc-compass-page-seen')!=='1')labels.push('compass');
      localStorage.setItem('ccnc-compass-page-seen','1');
      if(JSON.stringify(labels)!==JSON.stringify(list))localStorage.setItem('ccnc-widget-order',JSON.stringify(labels));
    }
  }catch{}
  const page=document.createElement('section'),dots=document.createElement('div');
  widget.append(page,dots); page.className='demoPage'; dots.className='demoDots';
  let call=false,startY=null,lastWheel=0;
  const select=form.elements.widget,button=document.querySelector('#callPreview');
  const pagePreference='ccnc-split-last-widget';
  try{const saved=localStorage.getItem(pagePreference);if(labels.includes(saved))select.value=saved;}catch(ignored){}
  const manager=document.createElement('section');
  manager.className='control-card widget-manager';
  form.after(manager);
  const names={clock:'시계',taxi:'택시미터기',media:'미디어',warmer:'열선 / 통풍',voice:'음성 답변',weather:'날씨',calendar:'일정',ev:'주행 가능 거리',power:'전력 소비량',sports:'스포츠',compass:'나침반',frame:'디지털 액자',easd:'e-ASD 주행음',sdkclock:'시계 예제 (SDK 앱)'};
  // StockCards.java와 같은 항목 구성. 빈 값이면 앱처럼 안내 문장만 보임.
  const weekday=d=>'일월화수목금토'[d.getDay()]+'요일';
  const cards={
    power:()=>({title:'전력 소비량',big:'2.4',unit:'kW 사용 중',sub:'',rows:[['구동','1.3 kW · 54%'],['공조','0.7 kW · 29%'],['전장품','0.3 kW · 13%'],['배터리 관리','0.1 kW · 4%']],foot:'방금 받음',empty:'차에서 전력 소비 정보를 아직 받지 못했어요.'}),
    weather:()=>({title:'날씨',big:'3',unit:'°C',sub:'맑음',rows:[['위치','서울 강남구'],['최고 / 최저','6° / -2°'],['강수 확률','10%'],['습도','45%'],['미세 / 초미세먼지','보통 / 좋음']],foot:'16:00 기준',empty:'블루링크 날씨 정보를 아직 받지 못했어요.'}),
    calendar:()=>{const d=new Date();return {title:'일정',big:(d.getMonth()+1)+'월 '+d.getDate()+'일',sub:weekday(d),rows:[['팀 회의','10:00'],['실차 시험','14:00'],['저녁 약속 · 양재','19:00']],foot:'외 1개 일정',empty:'연동된 일정이 없어요.'};},
    drivemode:()=>({title:'주행 모드',big:'ECO',sub:'연비를 우선해 부드럽게 달려요.',rows:[],foot:'방금 받음'}),
    ev:()=>({title:'주행 가능 거리',big:'312',unit:'km',sub:'',rows:[['배터리','68%'],['가까운 충전소','양재 환승주차장 급속 2기']],foot:'방금 받음'}),
    seat:()=>({title:'시트 위치',big:'1',unit:'번',sub:'운전자 위치 기억 1번',rows:[],foot:'방금 받음',empty:'저장한 시트 위치를 아직 받지 못했어요.'}),
    sports:()=>({title:'스포츠',big:'3 : 2',sub:'LG vs 두산 · 8회말',rows:[['KIA vs 삼성','18:30']],foot:'KBO',empty:'관심 팀 경기 정보가 없어요.'}),
    compass:()=>({title:'나침반',big:'북동',unit:'42°',sub:'',rows:[['고도','38 m'],['위도 / 경도','37.4842 / 127.0346']],foot:'',empty:'GPS 신호를 기다리는 중이에요.'})
  };
  function cardHtml(id){
    const c=cards[id](),esc=s=>String(s).replace(/[&<>"]/g,ch=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[ch]));
    const empty=stockIds.includes(id)&&!stockReceived.includes(id);
    return '<div class="sc-title">'+esc(c.title)+'</div>'
      +(empty||!c.big?'':'<div class="sc-big"><strong>'+esc(c.big)+'</strong>'+(c.unit?'<span>'+esc(c.unit)+'</span>':'')+'</div>')
      +(empty?'<div class="sc-sub">'+esc(c.empty||'차량에서 아직 정보를 받지 못했어요.')+'</div>':c.sub?'<div class="sc-sub">'+esc(c.sub)+'</div>':'')
      +'<div class="sc-rows">'+(empty?'':c.rows.slice(0,5).map(r=>'<div><span>'+esc(r[0])+'</span><span>'+esc(r[1])+'</span></div>').join(''))+'</div>'
      +'<div class="sc-foot">'+esc(empty?'':c.foot)+'</div>';
  }
  // 차에서 순정 데이터가 처음 오는 순간을 흉내: 받은 종류는 한 번만 자동으로 켜서 맨 뒤에 붙임(AddonAutoEnable.enableOnce).
  function receiveStock(){
    const auto=readList(stockAuto);
    for(const id of stockIds){
      if(!stockReceived.includes(id))stockReceived.push(id);
      if(!auto.includes(id)){auto.push(id);if(!labels.includes(id))labels.push(id);}
    }
    try{localStorage.setItem(stockStore,JSON.stringify(stockReceived));localStorage.setItem(stockAuto,JSON.stringify(auto));localStorage.setItem('ccnc-widget-order',JSON.stringify(labels));}catch(ignored){}
  }
  const sdkOption=()=>{if(!select.querySelector('option[value="sdkclock"]')){const o=document.createElement('option');o.value='sdkclock';o.textContent=names.sdkclock;select.append(o);}};
  if(sdkInstalled)sdkOption();
  function composeList(container,entries,usedTitle='사용 중'){
    // 2026-12-17: 끌어서 순서를 바꾸고, 다른 칸으로 끌어 켜고 끔. 버튼(↑ ↓ 추가 빼기)도 그대로 쓸 수 있음.
    container.className='composition-list';container.replaceChildren();
    const hint=document.createElement('p');hint.className='compose-hint';
    hint.textContent='끌어서 순서를 바꾸거나 옆 칸으로 옮기세요. 버튼으로도 됩니다.';container.append(hint);
    const used=entries.filter(item=>item.enabled);
    const dropOn=(src,enabled,index)=>{
      if(!src)return;
      if(enabled){if(src.enabled)src.moveTo&&src.moveTo(index);else src.enableAt&&src.enableAt(index);}
      else if(src.enabled&&src.toggle)src.toggle();
    };
    for(const enabled of [false,true]){
      const section=document.createElement('section'),heading=document.createElement('h4');
      heading.textContent=enabled?usedTitle:'사용 안 함';section.append(heading);container.append(section);
      section.dataset.zone=enabled?'on':'off';
      section.addEventListener('dragover',e=>{e.preventDefault();section.classList.add('drop-zone')});
      section.addEventListener('dragleave',e=>{if(!section.contains(e.relatedTarget))section.classList.remove('drop-zone')});
      section.addEventListener('drop',e=>{e.preventDefault();section.classList.remove('drop-zone');
        dropOn(entries.find(x=>x.id===e.dataTransfer.getData('text/plain')),enabled,used.length)});
      for(const entry of entries.filter(item=>item.enabled===enabled)){
        const row=document.createElement('div'),grip=document.createElement('i'),name=document.createElement('span');
        grip.className='compose-grip';grip.textContent='≡';grip.setAttribute('aria-hidden','true');
        name.textContent=entry.name;row.append(grip,name);section.append(row);
        const movable=enabled?Boolean(entry.moveTo||entry.toggle):Boolean(entry.enableAt||entry.toggle);
        row.draggable=movable;row.classList.toggle('fixed',!movable);
        row.addEventListener('dragstart',e=>{e.dataTransfer.setData('text/plain',entry.id);e.dataTransfer.effectAllowed='move';row.classList.add('dragging')});
        row.addEventListener('dragend',()=>{row.classList.remove('dragging');container.querySelectorAll('.drop-before,.drop-zone').forEach(el=>el.classList.remove('drop-before','drop-zone'))});
        row.addEventListener('dragover',e=>{e.preventDefault();e.stopPropagation();if(enabled)row.classList.add('drop-before');else section.classList.add('drop-zone')});
        row.addEventListener('dragleave',()=>row.classList.remove('drop-before'));
        row.addEventListener('drop',e=>{e.preventDefault();e.stopPropagation();row.classList.remove('drop-before');section.classList.remove('drop-zone');
          const src=entries.find(x=>x.id===e.dataTransfer.getData('text/plain'));
          if(src&&src.id!==entry.id)dropOn(src,enabled,used.indexOf(entry));});
        const action=(text,label,handler,cls)=>{
          const button=document.createElement('button');button.type='button';button.textContent=text;if(cls)button.className=cls;
          button.setAttribute('aria-label',entry.name+' '+label);button.disabled=!handler;
          if(handler)button.onclick=()=>{handler();container.querySelector('[data-id="'+entry.id+'"] button:not(:disabled)')?.focus()};
          row.append(button);
        };
        row.dataset.id=entry.id;
        if(enabled){action('↑','위로',entry.up);action('↓','아래로',entry.down);}
        action(entry.required?'필수':enabled?'빼기':'＋ 추가',entry.required?'항상 사용':enabled?'끄기':'켜기',entry.toggle,enabled?'compose-off':'compose-on');
      }
    }
  }
  function editPages(){
    manager.innerHTML='<h3>위젯 구성</h3><div></div>';
    const sdk=document.createElement('button');sdk.type='button';
    sdk.textContent=sdkInstalled?'SDK 예제 앱 삭제':'SDK 예제 앱 설치';
    sdk.title='SDK 규격(인텐트 필터와 meta-data)만 갖춘 앱을 설치하면 목록에 따로 추가하지 않아도 자동으로 켜집니다.';
    sdk.onclick=()=>{
      sdkInstalled=!sdkInstalled;try{localStorage.setItem(sdkKey,sdkInstalled?'1':'0');}catch(ignored){}
      if(sdkInstalled){if(!allPages.includes('sdkclock'))allPages.push('sdkclock');if(!labels.includes('sdkclock'))labels.push('sdkclock');sdkOption();select.value='sdkclock';}
      else{allPages.splice(allPages.indexOf('sdkclock'),1);labels=labels.filter(k=>k!=='sdkclock');select.querySelector('option[value="sdkclock"]')?.remove();if(select.value==='sdkclock'||!select.value)select.value=labels[0];}
      localStorage.setItem('ccnc-widget-order',JSON.stringify(labels));editPages();rememberPage();render();
    };
    manager.firstElementChild.after(sdk);
    const stock=document.createElement('button');stock.type='button';
    stock.textContent=stockReceived.length?'순정 위젯 데이터 지우기':'순정 위젯 데이터 받기 (예시)';
    stock.title='차에서 날씨·일정 같은 순정 분할 데이터가 처음 오면 그 페이지가 한 번만 자동으로 켜집니다. 지우면 데이터만 지우고 켜진 페이지는 그대로 둡니다.';
    stock.onclick=()=>{
      if(stockReceived.length){stockReceived=[];try{localStorage.setItem(stockStore,'[]');}catch(ignored){}}
      else receiveStock();
      editPages();render();
    };
    sdk.after(stock);
    const change=fn=>()=>{fn();localStorage.setItem('ccnc-widget-order',JSON.stringify(labels));editPages();rememberPage();render()};
    composeList(manager.lastElementChild,[...labels,...allPages.filter(id=>!labels.includes(id))].filter(id=>id!=='voice').map(id=>{
      const i=labels.indexOf(id),enabled=i>=0;
      const move=delta=>change(()=>{[labels[i],labels[i+delta]]=[labels[i+delta],id]});
      const place=to=>{const from=labels.indexOf(id);if(from>=0)labels.splice(from,1);labels.splice(from>=0&&to>from?to-1:to,0,id)};
      return {id,name:names[id],enabled,required:id==='clock',up:i>0&&move(-1),down:enabled&&i<labels.length-1&&move(1),
        moveTo:enabled&&(to=>change(()=>place(to))()),enableAt:!enabled&&(to=>change(()=>place(to))()),
        toggle:id!=='clock'&&change(()=>{labels=enabled?labels.filter(k=>k!==id):[...labels,id]})};
    }));
    if(!labels.includes(select.value))select.value=labels[0]||'';
    for(const option of select.options)option.disabled=!labels.includes(option.value);
  }
  editPages();
  function rememberPage(){try{localStorage.setItem(pagePreference,select.value);}catch(ignored){}}
  let ticks='';
  for(let i=0;i<12;i++)ticks+='<path transform="rotate('+i*30+' 220 220)" d="M220 34v'+(i%3===0?17:7)+'" />';
  const face='<svg viewBox="0 0 440 440"><circle cx="220" cy="220" r="210" fill="#384046"/><g stroke="#f5f6f5" stroke-width="8" stroke-linecap="round">'+ticks+'<path d="M220 220L146 146M220 220v155"/></g><circle cx="220" cy="220" r="13" fill="white"/></svg>';
  const content={
    clock:face+'<span>11월 30일 월요일</span>',
    taxi:'<div class="top"><span class="openApp">앱 열기</span></div><div class="top"><span class="status">서울 - 운행 대기</span><strong>130</strong></div><div class="horse"></div><div class="fare">28,700 원</div><div class="stats"><span>거리<br>33.16 km</span><span>운행<br>36:48</span><span>저속<br>07:11</span></div><div class="fareNote">기본 4,800 + 추가 23,900원</div><div class="demoActions"><span>운행 시작</span><span>시외</span></div>',
    warmer:'<div class="warm-title">열선 / 통풍</div><div class="warm-seats"><span>운전석</span><span>동승석</span><button data-seat="0" data-mode="heat" aria-label="운전석 열선"></button><button data-seat="1" data-mode="heat" aria-label="동승석 열선"></button><button class="wheel" aria-label="핸들 열선" aria-pressed="false"></button><button class="cool" data-seat="0" data-mode="cool" aria-label="운전석 통풍"></button><button class="cool" data-seat="1" data-mode="cool" aria-label="동승석 통풍"></button><span>뒷좌석 왼쪽</span><span>뒷좌석 오른쪽</span><button data-seat="2" data-mode="heat" aria-label="뒷좌석 왼쪽 열선"></button><button data-seat="3" data-mode="heat" aria-label="뒷좌석 오른쪽 열선"></button></div>',
    phone:'<span class="appLink">↗</span><div class="contact"><svg viewBox="0 0 100 100"><circle cx="50" cy="50" r="49" fill="#99aeb9"/><circle cx="50" cy="38" r="17" fill="#22313b"/><ellipse cx="50" cy="70" rx="30" ry="16" fill="#22313b"/></svg><div><small>전화 수신</small>현대자동차</div></div><div class="demoActions"><span style="background:#527f96;color:#fff">수신</span><span class="end">거절</span></div>'
  };
  function drawPage(widget,id,temporary){
    const page=widget.querySelector('.demoPage'),dots=widget.querySelector('.demoDots');
    const prev=widget.dataset.page;widget.dataset.page=id;
    for(const el of [widget.querySelector('.source'),widget.querySelector('.now')])el.hidden=id!=='media';
    page.hidden=id==='media';page.className='demoPage '+id+(cards[id]?' card':'');page.innerHTML=cards[id]?cardHtml(id):content[id]||'';
    // 차 화면 캡처(2026-12-17 16:1x, 1.2.0)에 맞춘 그림: 일정은 달력, 전력 소비량은 막대와 항목, 나침반은 눈금판.
    const received=k=>!stockIds.includes(k)||stockReceived.includes(k);
    if(id==='calendar'&&received('calendar')){
      const now=new Date(),y=now.getFullYear(),m=now.getMonth(),first=new Date(y,m,1).getDay(),days=new Date(y,m+1,0).getDate();
      let cells='';for(let i=0;i<first;i++)cells+='<i></i>';
      for(let d=1;d<=days;d++){const w=(first+d-1)%7;cells+='<i class="'+(w===0?'sun':w===6?'sat':'')+(d===now.getDate()?' today':'')+'">'+d+'</i>';}
      page.className='demoPage real cal';
      page.innerHTML='<div class="rw-title">일정</div><div class="cal-month">'+y+'년 '+(m+1)+'월</div><div class="cal-grid"><b class="sun">일</b><b>월</b><b>화</b><b>수</b><b>목</b><b>금</b><b class="sat">토</b>'+cells+'</div><div class="rw-sub">‹ <u class="on"></u><u></u> ›</div>';
    }
    if(id==='power'&&received('power')){
      const parts=[['구동','#2f9bff',0],['공조','#3193c4',.90],['전장품','#f0b429',.28],['배터리 관리','#b18cff',0]],sum=parts.reduce((a,p)=>a+p[2],0);
      page.className='demoPage real pow';
      page.innerHTML='<div class="rw-title">전력 소비량</div><div class="pow-big"><strong>'+sum.toFixed(2)+'</strong><span>kW 사용 중</span></div><div class="pow-bar">'+parts.filter(p=>p[2]>0).map(p=>'<i style="flex:'+p[2]+';background:'+p[1]+'"></i>').join('')+'</div>'
        +parts.map(p=>'<div class="pow-row"><i style="background:'+p[1]+'"></i><b>'+p[0]+'</b><span>'+p[2].toFixed(2)+' kW</span><em>'+Math.round(p[2]/sum*100)+'%</em></div>').join('');
    }
    if(id==='compass'){
      let ticks='';for(let i=0;i<60;i++)ticks+='<line x1="100" y1="'+(i%5===0?12:14)+'" x2="100" y2="'+(i%5===0?24:20)+'" transform="rotate('+(i*6)+' 100 100)" stroke="#fff" stroke-opacity="'+(i%5===0?.9:.45)+'" stroke-width="'+(i%5===0?2.2:1.2)+'"/>';
      page.className='demoPage real cmp';
      page.innerHTML='<div class="rw-title">나침반</div><svg class="cmp-dial" viewBox="0 0 200 200"><circle cx="100" cy="100" r="96" fill="none" stroke="#fff" stroke-opacity=".7" stroke-width="2"/>'+ticks
        +'<path d="M100 2 L92 16 L108 16Z" fill="#e5534b"/><g font-size="19" font-weight="700" text-anchor="middle" fill="#fff"><text x="100" y="50">S</text><text x="42" y="107">E</text><text x="158" y="107">W</text><text x="100" y="162" fill="#e5534b">N</text></g>'
        +'<path d="M100 58 L92 100 L108 100Z" fill="#c9ced2"/><path d="M100 142 L92 100 L108 100Z" fill="#e5534b"/><circle cx="100" cy="100" r="5" fill="#fff"/></svg>'
        +'<div class="cmp-dir"><strong>남</strong><span>182°</span></div><div class="cmp-info">고도 38 m · 37.4842, 127.0346</div><div class="rw-sub">‹ <u class="on"></u><u></u><u></u> ›</div>';
    }
    if(id==='weather'&&received('weather')){
      const cloud='<svg viewBox="0 0 64 44"><circle cx="44" cy="16" r="12" fill="#f5b942"/><path d="M14 40a11 11 0 0 1 2-21.8A15 15 0 0 1 45 20a10 10 0 0 1 3 20z" fill="#f2f4f5"/></svg>';
      const hour=(t,d)=>'<div><small>'+t+'</small>'+cloud+'<b>'+d+'°</b></div>';
      page.className='demoPage real wth';
      page.innerHTML='<div class="rw-title">날씨 · 서울 강남구</div><div class="wth-now">'+cloud+'<div><strong>8°</strong><b>구름 조금</b><span>최고 7° 최저 5°</span></div></div>'
        +'<div class="wth-chips"><i>강수 30%</i><i>습도 62%</i><i>미세먼지 좋음</i></div><div class="wth-hours">'+hour('지금',8)+hour('오후 7시',6)+hour('오후 10시',6)+'</div>'
        +'<div class="wth-foot"><span>4:09 PM 기준</span><div class="rw-sub">‹ <u class="on"></u><u></u> ›</div></div>';
    }
    if(id==='clock'){
      // 차처럼 지금 시각과 오늘 날짜를 보여 줌(예전엔 고정된 그림과 "11월 30일 월요일")
      const now=new Date(),mm=now.getMinutes()*6,hh=(now.getHours()%12)*30+now.getMinutes()/2;
      let t='';for(let i=0;i<12;i++)t+='<path transform="rotate('+i*30+' 220 220)" d="M220 34v'+(i%3===0?17:7)+'" />';
      page.innerHTML='<svg viewBox="0 0 440 440"><circle cx="220" cy="220" r="210" fill="#384046"/><g stroke="#f5f6f5" stroke-width="8" stroke-linecap="round">'+t
        +'<path stroke-width="12" transform="rotate('+hh+' 220 220)" d="M220 220v-105"/><path stroke-width="9" transform="rotate('+mm+' 220 220)" d="M220 220v-160"/></g><circle cx="220" cy="220" r="13" fill="white"/></svg>'
        +'<span>'+(now.getMonth()+1)+'월 '+now.getDate()+'일 '+'일월화수목금토'[now.getDay()]+'요일</span>';
    }
    if(id==='easd'){
      // 별도 앱(e-ASD 주행음)의 분할 위젯: 차종 · 음색 · 강도 고르기와 켜기 / 설정
      const g=(name,items,on)=>'<b>'+name+'</b>'+items.map((t,i)=>'<span'+(i===on?' class="on"':'')+'>'+t+'</span>').join('');
      page.className='demoPage real easd';
      page.innerHTML='<div class="easd-head"><strong>아이오닉 5 N · Ignition</strong><small>주행음 꺼짐</small></div><div class="easd-grid">'+g('차종',['6 N','5 N','e-ASD'],1)+g('음색',['Ignition','Evolution','Supersonic'],0)+g('강도',['약하게','보통','강하게'],2)+'</div><div class="easd-actions"><span>주행음 켜기</span><span>설정</span></div>';
      page.onclick=e=>{const cell=e.target.closest('.easd-grid span');if(!cell||widget.dataset.page!=='easd')return;let n=cell.previousElementSibling;while(n&&n.tagName!=='B'){n.classList.remove('on');n=n.previousElementSibling;}n=cell.nextElementSibling;while(n&&n.tagName!=='B'){n.classList.remove('on');n=n.nextElementSibling;}cell.classList.add('on');};
    }
    if(id==='ev'&&received('ev')){
      // 차의 주행 가능 거리: 240도 게이지, 가운데 거리, 아래 배터리
      const level=68,r=95,c=2*Math.PI*r,arc=c*240/360;
      page.className='demoPage real evp';
      page.innerHTML='<div class="rw-title">주행 가능 거리</div><svg class="ev-gauge" viewBox="0 0 240 230"><g fill="none" stroke-width="13" stroke-linecap="round" transform="rotate(150 120 120)"><circle cx="120" cy="120" r="'+r+'" stroke="currentColor" stroke-opacity=".15" stroke-dasharray="'+arc+' '+c+'"/><circle cx="120" cy="120" r="'+r+'" stroke="#2f9bff" stroke-dasharray="'+(arc*level/100)+' '+c+'"/></g>'
        +'<text x="120" y="128" text-anchor="middle" font-size="56" font-weight="700" fill="currentColor">312</text><text x="120" y="152" text-anchor="middle" font-size="16" fill="currentColor" opacity=".7">주행 가능 km</text>'
        +'<rect x="90" y="170" width="50" height="22" rx="5" fill="none" stroke="currentColor" stroke-width="2"/><rect x="141" y="177" width="4" height="8" fill="currentColor"/><rect x="93" y="173" width="'+(44*level/100)+'" height="16" rx="3" fill="#2f9bff"/><text x="152" y="187" font-size="14" font-weight="700" fill="currentColor">'+level+'%</text></svg><div class="rw-sub" style="justify-content:center">‹ <u class="on"></u><u></u><u></u> ›</div>';
    }
    if(id==='frame'){
      if(!stockReceived.includes('frame'))page.innerHTML='<div class="fr-empty">휴대폰의 마이현대 앱에서 이미지 업로드 후<br>디지털 액자 설정에서 업데이트 하십시오.</div>';
      else{
        const show=()=>{page.innerHTML='<img alt="디지털 액자 사진" src="'+framePictures[frameIndex%framePictures.length]+'">';};
        show();page.onclick=e=>{if(widget.dataset.page!=='frame')return;const r=page.getBoundingClientRect();frameIndex=(frameIndex+(e.clientX<r.left+r.width/2?framePictures.length-1:1))%framePictures.length;show();};
      }
    }
    if(id==='sdkclock'){
      // 예제 앱(examples/clock)이 구독 메시지의 ui_style·corner_radius를 읽어 보여 주는 모습
      const pleos=document.querySelector('.screen')?.classList.contains('style-pleos');
      const now=new Date();page.innerHTML='<time style="font-size:84px;text-align:center">'+String(now.getHours()).padStart(2,'0')+':'+String(now.getMinutes()).padStart(2,'0')+'</time><span style="text-align:center;color:#80ceef;font-size:24px">'+(pleos?'Pleos':'ccNC')+' · 모서리 '+(pleos?24:10)+'px</span>';
    }
    if(id==='voice'){
      // 음성인식 카카오 답변(날씨 등)을 분할화면 스타일로: 제목·지역·그림·안내 문장(실차는 순정 답변 화면에서 읽어 옴)
      const a=window.ccncVoiceAnswer;
      const esc=s=>String(s).replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));
      page.innerHTML=a?'<div class="va-title">'+esc(a.title)+'</div><div class="va-sub">'+esc(a.subtitle)+'</div>'
        +(a.weather?'<div class="va-weather"><span class="va-icon" aria-hidden="true">'+a.weather.icon+'</span><strong>'+a.weather.temp+'°</strong><span>'+esc(a.weather.state)+'<br><small>최고 '+a.weather.high+'° · 최저 '+a.weather.low+'° · 미세먼지 '+esc(a.weather.dust)+'</small></span></div>':'')
        +'<p class="va-body">'+esc(a.body)+'</p><div class="va-foot">'+esc(a.provider)+' · 방금</div>'
        :'<div class="va-title">음성 답변</div><p class="va-body">음성인식으로 "날씨 알려줘"처럼 물어보면 답이 여기에 보여요.</p>';
    }
    if(id==='warmer'){
      const heat = '<svg aria-hidden="true" style="background:currentColor;mask:url(./split-assets/hvac-seat-heat.png?v=pleos1) center/contain no-repeat"></svg>';
      const cool = '<svg aria-hidden="true" style="background:currentColor;mask:url(./split-assets/hvac-seat-cool.png?v=pleos1) center/contain no-repeat"></svg>';
      page.querySelectorAll('[data-seat]').forEach(b=>{b.dataset.level='0';b.innerHTML=(b.dataset.mode==='heat'?heat:cool)+ '<span class="steps" aria-hidden="true">'+'<i></i>'.repeat(Number(b.dataset.seat)<2?3:2)+'</span>'});
      const wheel=page.querySelector('.wheel');wheel.innerHTML=document.querySelector('.wheel-heat').innerHTML;wheel.setAttribute('aria-pressed',document.querySelector('.wheel-heat').getAttribute('aria-pressed'));
    }
    updateSeatButtons(page.querySelectorAll('[data-seat]'));
    dots.hidden=temporary;dots.innerHTML=labels.map(k=>'<i class="'+(k===id?'current':'')+'"></i>').join('');
    // 점은 넘길 때만 보이고 2초 뒤 흐려지며 사라짐(사용자 2026-12-16)
    if(!temporary&&prev&&prev!==id){dots.classList.add('show');clearTimeout(dots._fade);dots._fade=setTimeout(()=>dots.classList.remove('show'),2000);}
  }
  panel.previewPages=()=>labels.filter(id=>id!=='voice').map(id=>({id,name:names[id]}));
  // 새 음성 답변이 오면 분할 패널을 열고 "음성 답변" 페이지로(실차 1.0.14)
  window.addEventListener('ccnc-voice-answer',()=>{
    if(!labels.includes('voice')||call)return;
    select.value='voice';rememberPage();
    if(!form.elements.openPanel.checked){form.elements.openPanel.checked=true;form.elements.openPanel.dispatchEvent(new Event('change',{bubbles:true}));}
    render();
  });
  panel.drawPreview=(card,id,temporary=false)=>drawPage(card.shadowRoot.querySelector('#widget'),id,temporary);
  function render(){
    drawPage(widget,call?'phone':warmerOpen?'warmer':select.value,call||warmerOpen);
    button.textContent='전화 화면';button.setAttribute('aria-pressed',String(call));
    panel.setAttribute('aria-label',call?'전화 수신 화면':warmerOpen?'열선 / 통풍 팝업':(select.selectedOptions[0]?.textContent||'빈')+' 위젯');
  }
  function step(dir){
    if(call||warmerOpen||!labels.length)return;
    // 음성 답변은 차에서 위젯이 아니라 잠깐 뜨는 카드라서 넘길 때는 건너뜀
    const cycle=labels.filter(id=>id!=='voice');if(!cycle.length)return;
    select.value=cycle[(Math.max(0,cycle.indexOf(select.value))+dir+cycle.length)%cycle.length];
    rememberPage();render();
    const target=select.value==='media'?widget.querySelector('.now'):page;
    target.animate([{transform:'translateY('+ (dir>0?'22%':'-22%') +')',opacity:0},{transform:'translateY(0)',opacity:1}],{duration:280,easing:'ease-out'});
  }
  function setCall(open){
    if(open===call)return;
    call=open;render();
  }
  button.onclick=()=>setCall(!call);select.onchange=()=>{rememberPage();render()};
  form.elements.source.addEventListener('change',()=>{
    if(labels.includes('media'))select.value='media';
    rememberPage();render();
  });
  page.onclick=e=>{
    if(call&&e.target.closest('.end')){setCall(false);return}
    const b=e.target.closest('button');if(!b)return;
    if(b.classList.contains('wheel')){document.querySelector('.wheel-heat').click();return}
    if(b.dataset.seat!==undefined)stockSeatButton(Number(b.dataset.seat),b.dataset.mode)?.click();
  };
  widget.addEventListener('pointerdown',e=>{startY=e.clientY;if(!call&&!e.target.closest('button'))widget.setPointerCapture(e.pointerId)});
  widget.addEventListener('pointerup',e=>{if(startY!==null&&Math.abs(e.clientY-startY)>25)step(e.clientY<startY?1:-1);startY=null});
  widget.addEventListener('pointercancel',()=>{startY=null});
  widget.addEventListener('wheel',e=>{e.preventDefault();if(Math.abs(e.deltaY)>2&&Date.now()-lastWheel>320){step(Math.sign(e.deltaY));lastWheel=Date.now()}},{passive:false});
  const panelToggle=document.createElement('button');
  panelToggle.type='button';
  document.querySelector('#warmerPreview').before(panelToggle);
  function syncPanelToggle(){
    const open=form.elements.openPanel.checked;
    panelToggle.textContent=open?'분할 위젯 닫기':'분할 위젯 열기';
    panelToggle.setAttribute('aria-pressed',String(open));
    panelToggle.setAttribute('aria-expanded',String(open));
  }
  function setPanel(open){
    if(open===form.elements.openPanel.checked)return;
    form.elements.openPanel.checked=open;
    form.elements.openPanel.dispatchEvent(new Event('change',{bubbles:true}));
    if(open)panel.animate([{opacity:.5},{opacity:1}],{duration:160});
  }
  panelToggle.onclick=()=>setPanel(!form.elements.openPanel.checked);
  form.elements.openPanel.addEventListener('change',syncPanelToggle);
  syncPanelToggle();
  const warmerToggle=document.querySelector('#warmerPreview');
  const stockImage=document.createElement('div');
  stockImage.className='stock-warmer';
  stockImage.setAttribute('role','img');
  stockImage.setAttribute('aria-label','순정 열선 / 통풍 화면');
  document.querySelector('#warmerLayer').append(stockImage);
  stockImage.onclick=()=>{document.querySelector('#warmerLayer').hidden=true;warmerToggle.setAttribute('aria-pressed','false')};
  const modeLabel=document.createElement('label');
  modeLabel.textContent='열선 / 통풍 표시 ';
  const mode=document.createElement('select');
  mode.innerHTML='<option value="stock">순정</option><option value="popup">ccNC 스타일 팝업</option><option value="split" selected>분할화면 위젯</option>';
  mode.name='warmerDisplay';modeLabel.append(mode);warmerToggle.after(modeLabel);
  let previousOpen=false, warmerOpen=false, closingTimer;
  warmerToggle.onclick=()=>{
    clearTimeout(closingTimer);
    if(mode.value!=='split'){
      const layer=document.querySelector('#warmerLayer');
      layer.hidden=!layer.hidden;
      warmerToggle.setAttribute('aria-pressed',String(!layer.hidden));
      layer.querySelector('.climate-dialog').hidden=mode.value==='stock';
      stockImage.hidden=mode.value!=='stock';
      layer.querySelector('#warmerTitle').textContent='열선 / 통풍';
      return;
    }
    if(!warmerOpen){
      if(!closingTimer)previousOpen=form.elements.openPanel.checked;
      closingTimer=null;page.style.transition='';page.style.transform='';page.style.opacity='';
      warmerOpen=true;form.elements.openPanel.checked=true;
      if(!previousOpen){panel.animate([{translate:'100% 0'},{translate:'0 0'}],{duration:280,easing:'ease-out'});}
      form.elements.openPanel.dispatchEvent(new Event('change',{bubbles:true}));render();
      if(previousOpen)page.animate([{transform:'translateX(100%)'},{transform:'translateX(0)'}],{duration:280,easing:'ease-out'});
      warmerToggle.setAttribute('aria-pressed','true');
    }else{
      warmerOpen=false;warmerToggle.setAttribute('aria-pressed','false');
      if(!previousOpen)panel.animate([{translate:'0 0'},{translate:'100% 0'}],{duration:250,easing:'ease-in'});
      else {page.style.transition='transform .25s ease, opacity .25s ease';page.style.transform='translateX(100%)';page.style.opacity='0';}
      closingTimer=setTimeout(()=>{closingTimer=null;page.style.transition='';page.style.transform='';page.style.opacity='';form.elements.openPanel.checked=previousOpen;form.elements.openPanel.dispatchEvent(new Event('change',{bubbles:true}));render()},250);
    }
  };
  mode.onchange=()=>{
    document.querySelector('#warmerLayer').hidden=true;
    if(warmerOpen||closingTimer){clearTimeout(closingTimer);closingTimer=null;page.style.transition='';page.style.transform='';page.style.opacity='';warmerOpen=false;form.elements.openPanel.checked=previousOpen;form.elements.openPanel.dispatchEvent(new Event('change',{bubbles:true}));render()}
    warmerToggle.setAttribute('aria-pressed','false');
  };
  const pref='ccnc-climate-display-mode';
  try{
    const saved=localStorage.getItem(pref);
    if(Array.from(mode.options).some(o=>o.value===saved))mode.value=saved;
    else if(saved==='rail'||(!saved&&localStorage.getItem('ccnc-split-side-shortcuts')==='true')){
      mode.value='split';localStorage.setItem(pref,mode.value);
    }
  }catch(ignored){}
  const shortcuts=document.createElement('nav');
  shortcuts.className='side-shortcuts';
  shortcuts.setAttribute('aria-label','위젯 바로가기');
  function railIcon(name){
    const icon=document.createElement('span');
    icon.className='rail-symbol';icon.setAttribute('aria-hidden','true');
    icon.style.setProperty('--symbol','url("./split-assets/hvac-'+name+'.png?v=pleos1")');
    return icon;
  }
  const addAction=(label,symbol,action)=>{
    const key=document.createElement('button');
    key.type='button';key.title=label;key.setAttribute('aria-label',label);
    if(symbol)key.append(railIcon(symbol));
    key.onclick=action;shortcuts.append(key);return key;
  };
  function climateControl(label,initial,min,max,step,format,fanIcon,onAdjust){
    let value=initial;
    const group=document.createElement('div');
    group.className='climate-adjust';
    const output=document.createElement('output');
    output.setAttribute('aria-label',label);
    if(fanIcon)output.append(railIcon('fan'));
    const reading=document.createTextNode('');
    output.append(reading);
    const setValue=(next)=>{value=Math.min(max,Math.max(min,next));group.dataset.value=String(value);reading.data=format(value);up.disabled=value===max;down.disabled=value===min};
    group.setReading=setValue;
    const adjust=delta=>{setValue(value+delta);if(onAdjust)onAdjust(value)};
    const up=addAction(label+' 올리기','up',()=>adjust(step));
    const down=addAction(label+' 내리기','down',()=>adjust(-step));
    group.append(up,output,down);shortcuts.append(group);setValue(initial);return group;
  }
  function stockSeatButton(index,mode){
    const seat=document.querySelectorAll('#warmerLayer .seat-zone .climate-seat')[index];
    return seat?.querySelector('button.'+mode);
  }
  let synced=false;
  const temperatures=[];
  function seatZone(index,name){
    const zone=document.createElement('section');
    zone.className='rail-seat';
    zone.setAttribute('aria-label',name);
    const title=document.createElement('strong');
    title.textContent=name;
    const temperature=climateControl(name+' 온도',22,17,30,.5,v=>v.toFixed(1)+'°',false,value=>{
      if(index===0 && synced)temperatures[1].setReading(value);
      if(index===1 && synced)setSync(false);
    });
    temperatures[index]=temperature;
    temperature.classList.add('temperature');
    const seat=document.createElement('button');
    seat.type='button';seat.className='seat-rocker';seat.dataset.seat=String(index);
    seat.setAttribute('aria-label',name+' 시트 꺼짐');
    seat.onclick=()=>{
      const modes=seatModes[cycle.value];
      const current=modes.find(mode=>Number(stockSeatButton(index,mode)?.dataset.level)>0);
      const pending=nextSeatMode[index];
      const resume=pending && performance.now()<pending.expiresAt && modes.includes(pending.mode);
      const mode=current || (resume?pending.mode:modes[0]);
      const stock=stockSeatButton(index,mode);
      if(!stock)return;
      const level=current?Number(stock.dataset.level)-1:3;
      stock.dispatchEvent(new CustomEvent('seat-level',{detail:level}));
      nextSeatMode[index]=level===0 && modes.length>1
        ? {mode:modes[(modes.indexOf(mode)+1)%modes.length],expiresAt:performance.now()+3000}
        : null;
      syncSeatLevels();
    };
    const status=document.createElement('output');
    status.innerHTML='<span class="rail-level" aria-hidden="true"><i></i><i></i><i></i></span>';
    status.prepend(railIcon('seat'));
    seat.append(status);
    const firstSlot=document.createElement('div');
    firstSlot.className='seat-first-slot';
    firstSlot.append(title,index===0?temperature:seat);
    zone.append(firstSlot,index===0?seat:temperature);
    return zone;
  }
  const driverZone=seatZone(0,'운전석'),passengerZone=seatZone(1,'조수석');
  function syncSeatLevels(){
    updateSeatButtons([...shortcuts.querySelectorAll('[data-seat]'),...page.querySelectorAll('[data-seat]')]);
  }
  function updateSeatButtons(buttons){
    for(const button of buttons){
      const index=Number(button.dataset.seat);
      if(shortcuts.contains(button)){
        button.dataset.mode=Number(stockSeatButton(index,'cool')?.dataset.level)>0?'cool':'heat';
      }
      const source=stockSeatButton(index,button.dataset.mode);
      if(!source)continue;
      const level=Number(source.dataset.level);
      button.dataset.level=String(level);
      if(button.classList.contains('seat-rocker')){
        const mode=button.dataset.mode==='cool'?'통풍':'열선';
        const state=level?mode+' '+level+'단':'Off';
        button.querySelector('output').setAttribute('aria-label',source.dataset.label.split(' ')[0]+' 시트 '+state);
        button.title=state;
        button.setAttribute('aria-label',source.dataset.label.split(' ')[0]+' 시트 '+state);
      }else{
        button.setAttribute('aria-pressed',String(level>0));
        button.setAttribute('aria-label',source.getAttribute('aria-label'));
      }
      button.querySelectorAll('i').forEach((bar,i)=>bar.classList.toggle('on',i<level));
    }
  }
  document.querySelector('#warmerLayer').addEventListener('click',syncSeatLevels);
  let autoLevel=0;
  const autoKey=document.createElement('button');
  autoKey.type='button';autoKey.className='rail-auto';
  autoKey.innerHTML='<span>AUTO</span><span class="rail-level auto-bars" aria-hidden="true"><i></i><i></i><i></i></span>';
  function setAuto(level){
    autoLevel=level;
    autoKey.setAttribute('aria-label',level?'AUTO '+level+'단':'AUTO 꺼짐');
    autoKey.title=autoKey.getAttribute('aria-label');
    autoKey.querySelectorAll('i').forEach((bar,index)=>bar.classList.toggle('on',index<level));
  }
  autoKey.onclick=()=>setAuto(autoLevel===0?3:autoLevel-1);
  setAuto(0);
  function climateToggle(caption,label){
    const key=document.createElement('button');
    key.type='button';key.className='rail-toggle rail-text';key.textContent=caption;
    key.setAttribute('aria-label',label);key.setAttribute('aria-pressed','false');
    key.onclick=()=>key.setAttribute('aria-pressed',String(key.getAttribute('aria-pressed')!=='true'));
    return key;
  }
  const acKey=climateToggle('A/C','A/C');
  const cabinHeat=climateToggle('HEAT','HEAT · 실내 히터');
  cabinHeat.classList.add('rail-heater');
  const fanControl=climateControl('풍량',2,0,8,1,v=>v===0?'Off':String(v),true,()=>setAuto(0));
  const syncKey=document.createElement('button');
  syncKey.type='button';syncKey.className='rail-sync rail-text';syncKey.textContent='SYNC';
  syncKey.title='좌우 온도 동기화';syncKey.setAttribute('aria-label','SYNC · 좌우 온도 동기화');
  function setSync(enabled){
    synced=enabled;
    syncKey.setAttribute('aria-pressed',String(enabled));
    if(enabled)temperatures[1].setReading(Number(temperatures[0].dataset.value));
  }
  syncKey.onclick=()=>setSync(!synced);
  setSync(false);
  const heatKey=addAction('열선 / 통풍',null,()=>warmerToggle.click());
  heatKey.textContent='WAM';
  heatKey.title='WAM · 열선 / 통풍';
  heatKey.setAttribute('aria-label',heatKey.title);
  // WAM 상태 막대(사용자 2026-12-16): 시트 열선·핸들 열선 중 하나라도 켜지면 주황, 통풍만 켜지면 파랑, 모두 꺼지면 회색
  const syncWam=()=>{
    const on=mode=>[...document.querySelectorAll('#warmerLayer .seat-zone .climate-seat button.'+mode)].some(b=>Number(b.dataset.level)>0);
    const heat=on('heat')||document.querySelector('.wheel-heat')?.getAttribute('aria-pressed')==='true';
    const state=heat?'heat':on('cool')?'cool':'off';
    if(heatKey.dataset.state!==state){heatKey.dataset.state=state;heatKey.setAttribute('aria-label','WAM · 열선 / 통풍'+(heat?', 열선 켜짐':state==='cool'?', 통풍 켜짐':''));}
  };
  new MutationObserver(syncWam).observe(document.body,{subtree:true,attributes:true,attributeFilter:['data-level','aria-pressed']});
  setTimeout(syncWam,0);
  const mediaKey=addAction('일시정지','play',toggleMediaPlayback);
  const stockWheel=document.querySelector('.wheel-heat');
  const wheelKey=addAction('핸들 열선',null,()=>stockWheel.click());
  wheelKey.className='rail-toggle rail-wheel';
  wheelKey.append(stockWheel.querySelector('svg').cloneNode(true));
  function syncWheel(){
    const state=stockWheel.getAttribute('aria-pressed');
    wheelKey.setAttribute('aria-pressed',state);
    const wheel=page.querySelector('.wheel');
    if(wheel)wheel.setAttribute('aria-pressed',state);
  }
  new MutationObserver(syncWheel).observe(stockWheel,{attributes:true,attributeFilter:['aria-pressed']});
  syncWheel();
  const appsKey=addAction('Apps',null,()=>showPanel('Apps'));
  appsKey.innerHTML='<svg aria-hidden="true" viewBox="0 0 24 24"><path d="'+paths.Apps+'"/></svg>';
  const display=panel.parentElement;
  display.append(shortcuts);
  const outlets=['전면','하단','전면+하단','앞유리+하단'];
  // The artwork still contains the separate FRONT icon at sprite position 3.
  const outletSprite=[0,1,2,4];
  const outlet=document.createElement('button');
  outlet.type='button';outlet.className='air-outlet';
  let outletIndex=0;
  function drawOutlet(){
    const label=outlets[outletIndex];
    outlet.style.setProperty('--vent-position',outletSprite[outletIndex]*25+'%');
    outlet.setAttribute('aria-label','바람 방향 · '+label);
  }
  outlet.onclick=()=>{setAuto(0);outletIndex=(outletIndex+1)%outlets.length;drawOutlet()};
  drawOutlet();
  function glassButton(name,caption,icon){
    const key=addAction(name,icon,()=>key.setAttribute('aria-pressed',String(key.getAttribute('aria-pressed')!=='true')));
    key.className='rail-glass';
    key.append(document.createTextNode(caption));
    key.setAttribute('aria-pressed','false');
    return key;
  }
  const front=glassButton('앞유리 김서림 제거','FRONT','front');
  const rear=glassButton('뒷유리 열선','REAR','rear');
  const intake=addAction('외기 유입','intake',()=>setIntake(intake.getAttribute('aria-pressed')!=='true'));
  intake.className='rail-intake';
  function setIntake(recirc){
    intake.setAttribute('aria-pressed',String(recirc));
    intake.title=recirc?'내기 순환':'외기 유입';
    intake.setAttribute('aria-label',intake.title);
  }
  setIntake(false);
  const airQuality=document.createElement('button');
  airQuality.type='button';
  airQuality.setAttribute('aria-pressed','false');
  airQuality.className='rail-air-quality';
  airQuality.innerHTML='<svg viewBox="0 0 24 24" aria-hidden="true"><circle cx="8" cy="9" r="4"/><circle cx="17" cy="11" r="2"/><circle cx="13" cy="17" r="3"/></svg>';
  const grades={good:['좋음','#77c9fa'],normal:['보통','#82bad6'],poor:['나쁨','#ffab72'],missing:['—','#838e95']};
  const gradePicker=document.querySelector('#test-air-grade');
  for(const [key,[label]] of Object.entries(grades))gradePicker.add(new Option(key==='missing'?'수신 없음':label,key));
  function showAirQuality(){
    const [,color]=grades[gradePicker.value];
    const on=airQuality.getAttribute('aria-pressed')==='true';
    airQuality.style.setProperty('--air-icon',color);
    airQuality.title='공기질 '+gradePicker.selectedOptions[0].text+' · 공기청정 '+(on?'켜짐':'꺼짐');
    airQuality.setAttribute('aria-label',airQuality.title);
  }
  const airNotice=document.createElement('aside');
  airNotice.className='air-clean-notice';airNotice.setAttribute('role','status');airNotice.hidden=true;
  const infoMark=document.createElementNS('http://www.w3.org/2000/svg','svg');
  infoMark.setAttribute('viewBox','0 0 24 24');infoMark.setAttribute('aria-hidden','true');
  for(const [cx,cy,r] of [[8,9,4],[17,11,2],[13,17,3]]){
    const circle=document.createElementNS('http://www.w3.org/2000/svg','circle');
    circle.setAttribute('cx',cx);circle.setAttribute('cy',cy);circle.setAttribute('r',r);infoMark.append(circle);
  }
  const noticeText=document.createElement('span');airNotice.append(infoMark,noticeText);display.append(airNotice);
  let airNoticeTimer,airNoticeEnd;
  airQuality.onclick=()=>{
    airQuality.setAttribute('aria-pressed',String(airQuality.getAttribute('aria-pressed')!=='true'));
    showAirQuality();
    // Use the same geometry and OEM wording as the selected in-car notice.
    airNotice.style.cssText=panel.style.cssText;airNotice.style.zIndex='9';
    airNotice.style.borderRadius=form.elements.rounded.checked?'22px':'0';
    noticeText.textContent=airQuality.getAttribute('aria-pressed')==='true'?'공기청정모드가 실행되었습니다.':'공기청정모드가 종료되었습니다.';
    clearTimeout(airNoticeTimer);clearTimeout(airNoticeEnd);airNotice.hidden=false;
    airNotice.classList.remove('leaving');airNoticeTimer=setTimeout(()=>{
      airNotice.classList.add('leaving');airNoticeEnd=setTimeout(()=>{airNotice.hidden=true;},220);
    },4750);
  };
  gradePicker.onchange=showAirQuality;
  showAirQuality();
  const items=[
    ['temperature','운전석 온도 · 열선 / 통풍',driverZone],['fan','풍량',fanControl],['sync','SYNC · 좌우 온도 동기화',syncKey],
    ['outlet','바람 방향',outlet],['auto','AUTO 단계',autoKey],['ac','A/C',acKey],['heater','HEAT · 실내 히터',cabinHeat],['front','FRONT · 앞유리 김서림 제거',front],['rear','REAR · 뒷유리 열선',rear],['intake','내기 순환 / 외기 유입',intake],['wheel','핸들 열선',wheelKey],['air','공기질 · 공기청정',airQuality],['wam','WAM · 열선 / 통풍',heatKey],['media','미디어 재생 / 일시정지',mediaKey],['apps','Apps',appsKey],['passenger','조수석 온도 · 열선 / 통풍',passengerZone]
  ];
  const layoutKey='ccnc-rail-items-v1';
  let order=items.map(([id])=>id);
  let coversFooter=true;
  try{coversFooter=localStorage.getItem('ccnc-rail-covers-footer')!=='false'}catch{}
  const capacity=()=>coversFooter?10:9;
  const slotCost=id=>id==='temperature'||id==='passenger'?2:1;
  const hidden=new Set(['air','wheel','media','apps','sync','front','rear','intake','heater']);
  try{
    const saved=JSON.parse(localStorage.getItem(layoutKey));
    if(saved && Array.isArray(saved.order) && Array.isArray(saved.hidden)){
      order=[...new Set([...saved.order.filter(id=>order.includes(id)),...order])];
      hidden.clear();
      // Older layouts counted fan and SYNC as one slot. Preserve all chosen slots.
      if(!saved.order.includes('sync')){
        order=order.filter(id=>id!=='sync');
        order.splice(order.indexOf('fan')+1,0,'sync');
        const oldCount=saved.order.filter(id=>!saved.hidden.includes(id)).length;
        if(saved.hidden.includes('fan') || oldCount>=7)hidden.add('sync');
      }
      for(const id of ['auto','ac','outlet','front','rear','intake','heater','wheel','air'])if(!saved.order.includes(id))hidden.add(id);
      saved.hidden.filter(id=>order.includes(id)).forEach(id=>hidden.add(id));
    }
  }catch(ignored){}
  // Keep previously enabled seat controls when upgrading seven-item layouts.
  let remaining=capacity()-order.filter(id=>slotCost(id)===2&&!hidden.has(id)).length*2;
  for(const id of order){
    if(hidden.has(id)||slotCost(id)===2)continue;
    if(remaining>0)remaining--;else hidden.add(id);
  }
  const editor=document.createElement('section');
  editor.className='shortcut-editor';
  editor.innerHTML='<h3>공조바 구성</h3><label><input type="checkbox" id="rail-enabled" checked>공조바 사용</label><p>운전석과 조수석은 각각 2칸, 나머지 버튼은 1칸을 사용합니다.</p><div></div>';
  const seatModes={heatFirst:['heat','cool'],coolFirst:['cool','heat'],heatOnly:['heat'],coolOnly:['cool']};
  const nextSeatMode=[null,null];
  const cycleLabel=document.createElement('label');
  cycleLabel.className='option-row';cycleLabel.textContent='시트 버튼 순서';
  const cycle=document.createElement('select');
  for(const [key,text] of Object.entries({heatFirst:'열선부터',coolFirst:'통풍부터',heatOnly:'열선만',coolOnly:'통풍만'}))cycle.add(new Option(text,key));
  try{const saved=localStorage.getItem('ccnc-seat-cycle');if(Object.hasOwn(seatModes,saved))cycle.value=saved}catch{}
  let customSeatCycle=cycle.value;
  cycle.onchange=()=>{
    customSeatCycle=cycle.value;nextSeatMode.fill(null);
    try{localStorage.setItem('ccnc-seat-cycle',customSeatCycle)}catch{}
  };
  cycleLabel.append(cycle);editor.querySelector('p').before(cycleLabel);
  const cycleHelp=document.createElement('p');
  cycleHelp.id='seat-cycle-help';
  cycleHelp.textContent='열선부터·통풍부터 설정에서는 시트가 꺼진 뒤 3초 안에 다시 누르면 반대 기능이 3단으로 켜집니다. 3초가 지나면 선택한 우선 기능이 3단으로 켜집니다.';
  cycle.setAttribute('aria-describedby',cycleHelp.id);
  cycleLabel.after(cycleHelp);
  const seasonal={
    winter:['temperature','wheel','heater','fan','front','rear','passenger'],
    summer:['temperature','ac','fan','sync','intake','air','passenger']
  };
  const preset=document.createElement('select');
  for(const [value,title] of [['custom','내 구성'],['winter','겨울 추천'],['summer','여름 추천']])preset.add(new Option(title,value));
  const presetLabel=document.createElement('label');
  presetLabel.className='option-row';presetLabel.append('공조바 배치',preset);cycleLabel.before(presetLabel);
  let customOrder=order.slice(),customHidden=[...hidden];
  const fullProfile={order:customOrder,hidden:customHidden};
  let compactProfile;
  try{
    const saved=JSON.parse(localStorage.getItem(layoutKey+'-compact'));
    if(saved&&Array.isArray(saved.order)&&Array.isArray(saved.hidden))compactProfile=saved;
  }catch{}
  function selectProfile(){
    const profile=coversFooter?fullProfile:(compactProfile||fullProfile);
    customOrder=[...new Set([...profile.order.filter(id=>fullProfile.order.includes(id)),...fullProfile.order])];
    customHidden=profile.hidden.slice();
  }
  selectProfile();
  const coverLabel=document.createElement('label');
  coverLabel.className='option-row';
  const coverChoice=document.createElement('select');
  coverChoice.add(new Option('YES','yes'));coverChoice.add(new Option('NO','no'));
  coverChoice.value=coversFooter?'yes':'no';
  coverLabel.append('공조바로 하단바 덮기',coverChoice);
  presetLabel.before(coverLabel);
  coverChoice.onchange=()=>{
    coversFooter=coverChoice.value==='yes';
    try{localStorage.setItem('ccnc-rail-covers-footer',String(coversFooter))}catch{}
    selectProfile();loadPreset();applyLayout();syncShortcuts();
  };
  const presetKey='ccnc-rail-preset-v1';
  function loadPreset(){
    const selected=seasonal[preset.value];
    cycle.value=({winter:'heatOnly',summer:'coolOnly'})[preset.value]||customSeatCycle;
    cycle.disabled=Boolean(selected);
    nextSeatMode.fill(null);
    order=selected?[...selected,...customOrder.filter(id=>!selected.includes(id))]:customOrder.slice();
    hidden.clear();
    for(const id of selected?order.filter(id=>!selected.includes(id)):customHidden)hidden.add(id);
    let available=capacity()-order.filter(id=>!hidden.has(id)&&slotCost(id)===2).length*2;
    for(const id of order){
      if(hidden.has(id)||slotCost(id)===2)continue;
      if(available>0)available--;else hidden.add(id);
    }
  }
  try{const saved=localStorage.getItem(presetKey);if(Object.hasOwn(seasonal,saved))preset.value=saved}catch{}
  loadPreset();
  preset.onchange=()=>{
    loadPreset();applyLayout();syncShortcuts();
    try{localStorage.setItem(presetKey,preset.value)}catch{}
  };
  form.append(editor);
  const railEnabled=editor.querySelector('#rail-enabled');
  try{railEnabled.checked=localStorage.getItem('ccnc-rail-enabled')!=='false'}catch{}
  railEnabled.onchange=()=>{
    try{localStorage.setItem('ccnc-rail-enabled',String(railEnabled.checked))}catch{}
    syncShortcuts();
  };
  function applyLayout(){
    const active=order.filter(id=>!hidden.has(id));
    const roomyHeight=id=>id==='temperature'||id==='passenger'?150:id==='fan'?82:id==='wheel'?60:id==='front'||id==='rear'?58:48;
    const needed=active.reduce((sum,id)=>sum+roomyHeight(id),0)+Math.max(0,active.length-1)*6;
    display.classList.toggle('rail-dense',needed>(coversFooter?720:635)-32);
    const usedSlots=active.reduce((sum,id)=>sum+slotCost(id),0);
    // 추천 배치에서 손대면 그 배치를 '내 구성'으로 가져와 바로 고침(예전엔 '내 구성'을 먼저 골라야 했음)
    const change=fn=>()=>{if(preset.value!=='custom'){preset.value='custom';try{localStorage.setItem(presetKey,'custom')}catch{}}fn();saveLayout();applyLayout()};
    const entries=order.map(id=>{
      const [,name,element]=items.find(item=>item[0]===id);
      const enabled=!hidden.has(id),i=active.indexOf(id);
      element.hidden=!enabled;shortcuts.append(element);
      const move=delta=>change(()=>{const a=order.indexOf(id),b=order.indexOf(active[i+delta]);[order[a],order[b]]=[order[b],order[a]]});
      const editable=true;
      const place=to=>{const target=active.filter(k=>k!==id)[to>active.indexOf(id)&&active.includes(id)?to-1:to];order.splice(order.indexOf(id),1);order.splice(target===undefined?order.length:order.indexOf(target),0,id)};
      return {id,name:name+(slotCost(id)===2?' · 2칸':''),enabled,up:editable&&i>0&&move(-1),down:editable&&enabled&&i<active.length-1&&move(1),
        moveTo:enabled&&(to=>change(()=>place(to))()),enableAt:!enabled&&usedSlots+slotCost(id)<=capacity()&&(to=>change(()=>{hidden.delete(id);place(to)})()),
        toggle:editable&&(enabled||usedSlots+slotCost(id)<=capacity())&&change(()=>enabled?hidden.add(id):hidden.delete(id))};
    });
    composeList(editor.querySelector(':scope > div'),entries,'사용 중 · '+usedSlots+'/'+capacity()+'칸');
  }
  function saveLayout(){
    customOrder=order.slice();customHidden=[...hidden];
    const profile={order:customOrder,hidden:customHidden};
    if(coversFooter)Object.assign(fullProfile,profile);else compactProfile=profile;
    try{localStorage.setItem(coversFooter?layoutKey:layoutKey+'-compact',JSON.stringify(profile))}catch(ignored){}
    for(const [id,,element] of items)element.hidden=hidden.has(id);
    syncShortcuts();
  }
  applyLayout();
  const edge=document.createElement('button');
  edge.type='button';edge.className='climate-edge drawer-grip';display.append(edge);
  const splitGrip=document.createElement('button');
  splitGrip.type='button';splitGrip.className='split-grip drawer-grip';display.append(splitGrip);
  function setupGripFade(grip){
    let timer;
    function reveal(){
      grip.classList.add('grip-visible');
      clearTimeout(timer);
      timer=setTimeout(()=>grip.classList.remove('grip-visible'),2000);
    }
    for(const event of ['pointerenter','pointerdown','pointerup','focus'])grip.addEventListener(event,reveal);
    reveal();
    return reveal;
  }
  const revealSplitGrip=setupGripFade(splitGrip);
  const revealClimateGrip=setupGripFade(edge);
  let splitStart=null,skipClickUntil=0;
  splitGrip.onpointerdown=e=>{
    if(!e.isPrimary||e.button!==0)return;
    splitStart=e.clientX;splitGrip.setPointerCapture(e.pointerId);
  };
  splitGrip.onpointercancel=()=>{splitStart=null};
  splitGrip.onpointerup=e=>{
    if(splitStart===null)return;
    const dx=e.clientX-splitStart;splitStart=null;
    if(Math.abs(dx)>12){skipClickUntil=performance.now()+400;setPanel(dx<0);}
  };
  splitGrip.onclick=e=>{if(!e.detail||performance.now()>skipClickUntil)setPanel(!form.elements.openPanel.checked)};
  form.elements.openPanel.addEventListener('change',revealSplitGrip);
  let detached=false,panelRailOpen=true,drag=null,ignoreClickUntil=0,previousPanelOpen=null;
  const railToggle=document.createElement('button');
  railToggle.type='button';panelToggle.after(railToggle);
  function drawerAvailable(){
    const sheet=display.querySelector('.sheet');
    return railEnabled.checked && hidden.size<items.length && (sheet.hidden || sheet.classList.contains('apps-sheet'));
  }
  function finishDrag(open){
    revealClimateGrip();drag=null;shortcuts.style.transform='';
    if(panel.hidden)detached=open;else panelRailOpen=open;
    syncShortcuts();
  }
  for(const surface of [edge,shortcuts]){
    surface.addEventListener('pointerdown',e=>{
      if(!document.querySelector('#warmerLayer').hidden||!drawerAvailable()||!e.isPrimary||e.button!==0)return;
      e.stopPropagation();
      e.target.setPointerCapture(e.pointerId);
      drag={id:e.pointerId,x:e.clientX,y:e.clientY,open:!shortcuts.hidden,moved:false};
    });
    surface.addEventListener('pointermove',e=>{
      if(!drag||drag.id!==e.pointerId)return;
      const distance=e.clientX-drag.x;
      if(!drag.moved){
        if(Math.abs(e.clientY-drag.y)>Math.abs(distance)+5){finishDrag(drag.open);return}
        if((drag.open?distance:-distance)<5)return;
        drag.moved=true;surface.setPointerCapture(e.pointerId);shortcuts.hidden=false;
      }
      const width=shortcuts.getBoundingClientRect().width;
      const offset=Math.min(width,Math.max(0,(drag.open?0:width)+distance));
      shortcuts.style.transform='translateX('+offset+'px)';
    });
    surface.addEventListener('pointerup',e=>{
      if(!drag||drag.id!==e.pointerId)return;
      e.stopPropagation();
      const {open,moved,x}=drag;
      if(moved)ignoreClickUntil=performance.now()+350;
      const passed=Math.abs(e.clientX-x)>=shortcuts.getBoundingClientRect().width*.38;
      finishDrag(moved&&passed?!open:open);
    });
    surface.addEventListener('pointercancel',()=>{if(drag)finishDrag(drag.open)});
    surface.addEventListener('click',e=>{
      if(e.detail && performance.now()<ignoreClickUntil){e.preventDefault();e.stopImmediatePropagation()}
    },true);
  }
  railToggle.onclick=()=>finishDrag(shortcuts.hidden);
  edge.onclick=()=>finishDrag(shortcuts.hidden);
  form.elements.openPanel.addEventListener('change',()=>{drag=null;shortcuts.style.transform='';syncShortcuts()});
  function syncShortcuts(){
    coverChoice.disabled=!railEnabled.checked;
    display.classList.toggle('rail-above-footer',!coversFooter);
    const available=!display.matches('.without-split,.split-inactive')&&drawerAvailable();
    if(!available){detached=false;drag=null;shortcuts.style.transform=''}
    const modalOpen=!document.querySelector('#warmerLayer').hidden;
    panelToggle.disabled=modalOpen||display.matches('.without-split,.split-inactive');
    splitGrip.hidden=call||warmerOpen||!display.querySelector('.sheet').hidden||!document.querySelector('#warmerLayer').hidden;
    const openPanel=!panel.hidden;
    if(previousPanelOpen!==null && previousPanelOpen!==openPanel){detached=false;panelRailOpen=openPanel;drag=null;shortcuts.style.transform='';}
    previousPanelOpen=openPanel;
    edge.hidden=modalOpen || !available;
    display.classList.toggle('split-visible',openPanel);
    splitGrip.setAttribute('aria-expanded',String(openPanel));
    splitGrip.setAttribute('aria-label',openPanel?'분할 위젯 손잡이 · 접기':'분할 위젯 손잡이 · 열기');
    
    
    const enabled=available && (openPanel ? panelRailOpen : detached);
    edge.disabled=modalOpen || !available;edge.dataset.joined=String(openPanel);
    railToggle.disabled=modalOpen || !available;
    railToggle.textContent=enabled?'공조바 닫기':'공조바 열기';
    railToggle.setAttribute('aria-expanded',String(enabled));
    railToggle.setAttribute('aria-pressed',String(enabled));
    edge.setAttribute('aria-expanded',String(enabled));edge.setAttribute('aria-label',enabled?'공조 바 접기':'공조 바 열기');
    shortcuts.hidden=!enabled && !drag?.moved;display.classList.toggle('has-shortcut-rail',enabled);
    heatKey.setAttribute('aria-pressed',warmerToggle.getAttribute('aria-pressed'));
    mediaKey.disabled=form.elements.source.value==='off';
    mediaKey.title=playing?'일시정지':'재생';mediaKey.setAttribute('aria-label',mediaKey.title);
    mediaKey.firstElementChild.style.setProperty('--symbol',playing?'url("./split-assets/element-3.png")':'url("./split-assets/hvac-play.png")');
  }
  mode.addEventListener('change',()=>{try{localStorage.setItem(pref,mode.value)}catch(ignored){}syncShortcuts()});
  form.elements.source.addEventListener('change',syncShortcuts);
  const changes=new MutationObserver(syncShortcuts);
  changes.observe(display.querySelector('.sheet'),{attributes:true,attributeFilter:['hidden','class']});
  changes.observe(document.querySelector('#warmerLayer'),{attributes:true,attributeFilter:['hidden']});
  changes.observe(panel,{attributes:true,attributeFilter:['hidden']});
  changes.observe(widget,{attributes:true,attributeFilter:['data-page']});
  changes.observe(warmerToggle,{attributes:true,attributeFilter:['aria-pressed']});
  changes.observe(document.querySelector('.media'),{attributes:true,attributeFilter:['class']});
  syncShortcuts();
  render();
})();
