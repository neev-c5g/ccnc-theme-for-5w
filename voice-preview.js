(() => {
  'use strict';
  const screen=document.querySelector('.screen');
  const controls=document.querySelector('.test-toolbar [aria-label="동작 테스트"]');
  if(!screen||!controls||screen.querySelector('.voice-preview'))return;
  // 순정 음성인식(com.mobis.voicehandler) 예시 문구 리소스에서 가져온 문구. { }는 순정 화면의 강조 부분.
  // 실차 로그(2026-12-15): 시작·재시도마다 앱이 하나를 무작위로 고름 ("set server random command").
  const PHRASES=[
    '사무실로 안내해줘','오늘 뉴스 알려줘','{길 안내} 양재역 주변 충전소','홍길동{에게 내 차 위치 공유}',
    '{길 안내} 양재역 주변 주유소','{길 안내} 가까운 주차장','{길 안내} 이 근처 편의점','홍길동{에게 전화}',
    '홍길동{에게 문자 전송}','<가수 이름> {노래 틀어줘}','{FM} 89.1','미디어 {음량 올려줘}',
    '{무드 등} 빨간색으로 변경해 줘','{설정 검색} 블루투스','충전소 {경유지 추가해 줘}','타이어 {점검 방법 알려줘}',
    '엔진 경고등{이 뭐야?}','날씨 브리핑 {설정 변경해 줘}'
  ];
  const button=document.createElement('button');
  button.type='button';button.textContent='음성인식';button.setAttribute('aria-pressed','false');
  const overlay=document.createElement('div');
  overlay.className='voice-preview';overlay.hidden=true;overlay.setAttribute('role','status');
  overlay.setAttribute('aria-label','음성인식 화면 예시');
  overlay.innerHTML='<div class="voice-wave" aria-hidden="true"><i></i><i></i><i></i><i></i></div><div class="voice-text"></div>';
  const text=overlay.querySelector('.voice-text');
  const wave=overlay.querySelector('.voice-wave'),bars=[...wave.children];
  // 말풍선이 새 문구로 바뀔 때마다 위에서 내려옴
  const drop=()=>{text.classList.remove('enter');void text.offsetWidth;text.classList.add('enter');};
  // 점: 열릴 때 한 번만 출렁. 말할 때만 막대처럼 높이가 바뀜
  const intro=()=>{wave.classList.remove('intro');void wave.offsetWidth;wave.classList.add('intro');};
  let barTimer=null;
  const speak=on=>{clearInterval(barTimer);bars.forEach(b=>b.style.height='');if(!on)return;
    barTimer=setInterval(()=>bars.forEach(b=>b.style.height=(.83+Math.random()*1.5).toFixed(2)+'cqw'),110);};
  let timers=[], last=-1;
  const esc=s=>s.replace(/[&<>]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;'}[c]));
  let phrase=function(){
    let i;do{i=Math.floor(Math.random()*PHRASES.length)}while(i===last&&PHRASES.length>1);last=i;
    text.innerHTML='"'+esc(PHRASES[i]).replace(/\{([^}]*)\}/g,'<b>$1</b>')+'"';drop();
  };
  function close(){speak(false);overlay.classList.remove('done');text.classList.remove('heard');timers.forEach(clearTimeout);timers=[];overlay.hidden=true;button.setAttribute('aria-pressed','false');}
  function open(){
    // 음성인식이 시작되면 앱 서랍은 닫힘(테마 1.0.11)
    if(typeof activePanel!=='undefined'&&activePanel==='Apps'&&typeof showPanel==='function')showPanel(null);
    overlay.hidden=false;button.setAttribute('aria-pressed','true');intro();phrase();
    // 카플레이가 연결돼 있으면 DiPO가 "길게 누르면 Siri" 안내를 띄움 → 분할화면 1.0.7은 위쪽 배너로
    window.stockNoticeShow?.(['','Apple CarPlay','음성인식 버튼을 길게 누르면 Siri가 실행됩니다.','carplay'],{above:true});
    // 말이 없으면 한 번 재시도하며 문구가 바뀌고, 그 뒤 종료 (실차와 같은 흐름, 시간은 줄임)
    timers.push(setTimeout(phrase,6000),setTimeout(close,12000));
  }
  button.addEventListener('click',()=>overlay.hidden?open():close());
  // 말하면: 예시 문구 대신 인식 중인 문장이 실시간으로 채워지는 모습 (실차 연결은 인식 결과 로그 확인 후)
  const talk=document.createElement('button');
  talk.type='button';talk.textContent='음성인식에 말하기';
  // 실차 로그(2026-12-15 18:46) 순정 중간 결과 순서 그대로: 서버가 단어 단위로 고쳐 가며 보냄
  // 카카오 i 날씨 답변 예시(실차 로그 2026-12-16 17:53 형식): 분할화면 "음성 답변" 페이지로 보냄
  function answerWeather(){
    window.ccncVoiceAnswer={title:'오늘 날씨',subtitle:'서울특별시 중구 봉래동',weather:{icon:'🌧',temp:7,state:'비',high:9,low:4,dust:'좋음'},
      body:'현재 봉래동은 비가 와요. 이후에도 비가 오겠어요. 기온은 7도예요. 미세먼지 농도는 좋음이에요. 우산 챙기세요.',provider:'카카오 i'};
    window.dispatchEvent(new Event('ccnc-voice-answer'));
  }
  // 주식 답변 예시(실차 1.3.20~): 종목명, 현재가(큰 글자), 등락(내리면 파랑, 오르면 빨강). 숫자는 예시 값
  function answerStock(){
    window.ccncVoiceAnswer={title:'현대차',subtitle:'주식 시세',stock:{price:'213,500',change:'▼ 1,500 (-0.70%)',down:true},body:'',provider:'카카오 i'};
    window.dispatchEvent(new Event('ccnc-voice-answer'));
  }
  const SAID=[['그','그는','근처','근처 충전소','근처 충전소 찾아줘'],['현대','현대자동차에','현대자동차에 전화해','현대자동차에 전화해 줘'],['오늘','오늘 날씨','오늘 날씨 어때'],['현대차','현대차 주가','현대차 주가 알려','현대차 주가 알려 줘']];
  const GAP=[110,200,800,400];
  // 누를 때마다 순서대로: 날씨 → 주식 → 충전소 → 전화 (무작위면 답변 카드 예시를 못 보고 지나감)
  const ORDER=[2,3,0,1];let turn=0;
  talk.addEventListener('click',()=>{
    if(overlay.hidden)open();
    timers.forEach(clearTimeout);timers=[];
    const said=SAID[ORDER[turn++%ORDER.length]];
    text.classList.add('heard');let n=0;text.textContent='';
    // 말소리 크기 흉내: 말하는 동안 가운데 빛이 커졌다 작아짐(실차는 마이크 크기를 아직 못 읽어 단어가 들어올 때마다 부풂)
    let lvl=0,target=0;const pulse=setInterval(()=>{if(!text.classList.contains('heard')){clearInterval(pulse);overlay.style.removeProperty('--lvl');return;}if(Math.random()<.35)target=.25+Math.random()*.75;target*=.9;lvl+=(target-lvl)*.35;overlay.style.setProperty('--lvl',lvl.toFixed(3));},60);
    if(style.value!=='pleos')speak(true);
    const step=()=>{if(n===0)drop();text.textContent=said[n];n++;if(n<said.length)timers.push(setTimeout(step,GAP[(n-1)%GAP.length]+150));else timers.push(setTimeout(()=>{speak(false);if(/날씨/.test(said[said.length-1]))answerWeather();else if(/주가/.test(said[said.length-1]))answerStock();if(style.value==='pleos'){overlay.classList.add('done');text.classList.remove('heard');timers.push(setTimeout(close,2200));}else{text.classList.remove('heard');close();}},style.value==='pleos'?900:2500));};
    step();
  });
  // 분할 위젯·알림 배너 스타일(ui-style): 창 모서리·색. 실차는 분할화면 설정 '스타일'.
  const uiLabel=document.createElement('label');uiLabel.textContent='분할 위젯 스타일 ';
  const ui=document.createElement('select');ui.setAttribute('aria-label','스타일');
  ui.innerHTML='<option value="ccnc">ccNC</option><option value="pleos">Pleos</option>';
  ui.value=localStorage.getItem('ccnc-simulator-ui-style')||'ccnc';
  const applyUi=()=>{screen.classList.toggle('style-pleos',ui.value==='pleos');localStorage.setItem('ccnc-simulator-ui-style',ui.value);};
  ui.addEventListener('change',applyUi);applyUi();uiLabel.append(ui);
  // 알림 스타일(notice-style, 분리 2026-12-17): 알림 배너·전화 배너·공기청정 알림의 색과 모서리. 처음엔 분할 위젯 스타일에서 가져옴.
  const noticeLabel=document.createElement('label');noticeLabel.textContent='알림 스타일 ';
  const noticeStyle=document.createElement('select');noticeStyle.setAttribute('aria-label','알림 스타일');
  noticeStyle.innerHTML='<option value="ccnc">ccNC</option><option value="pleos">Pleos</option>';
  noticeStyle.value=localStorage.getItem('ccnc-simulator-notice-style')||ui.value;
  const applyNotice=()=>{screen.classList.toggle('notice-pleos',noticeStyle.value==='pleos');localStorage.setItem('ccnc-simulator-notice-style',noticeStyle.value);};
  noticeStyle.addEventListener('change',applyNotice);applyNotice();noticeLabel.append(noticeStyle);
  // 음성인식 스타일(voice-style, 분리 2026-12-16): 기본 Pleos, 처음엔 예전 공용 값에서 가져옴
  const styleLabel=document.createElement('label');styleLabel.textContent='음성인식 스타일 ';
  const style=document.createElement('select');style.setAttribute('aria-label','음성인식 스타일');
  style.innerHTML='<option value="ccnc">ccNC</option><option value="pleos">Pleos</option>';
  style.value=localStorage.getItem('ccnc-simulator-voice-style')||'ccnc';
  const apply=()=>{screen.classList.toggle('voice-pleos',style.value==='pleos');localStorage.setItem('ccnc-simulator-voice-style',style.value);};
  style.addEventListener('change',apply);apply();styleLabel.append(style);
  // 앱서랍 스타일(분리, 테마 1.0.13·설정앱 1.0.5): 기본 Pleos
  const drawerLabel=document.createElement('label');drawerLabel.textContent='앱서랍 스타일 ';
  const drawer=document.createElement('select');drawer.setAttribute('aria-label','앱서랍 스타일');
  drawer.innerHTML='<option value="ccnc">ccNC</option><option value="pleos">Pleos</option>';
  drawer.value=localStorage.getItem('ccnc-simulator-drawer-style')||'pleos';
  const applyDrawer=()=>{screen.classList.toggle('drawer-pleos',drawer.value==='pleos');localStorage.setItem('ccnc-simulator-drawer-style',drawer.value);};
  drawer.addEventListener('change',applyDrawer);applyDrawer();drawerLabel.append(drawer);
  // Pleos는 예시 문구 대신 '듣고 있어요'만, 따옴표 없이
  const basePhrase=phrase;phrase=function(){if(style.value==='pleos'){text.textContent='듣고 있어요';return;}basePhrase();};
  // 화면 모드(공용 설정 ui-mode): 자동은 차량 주야간(#theme 버튼)을 따름, 블랙·화이트는 고정
  const modeLabel=document.createElement('label');modeLabel.textContent='화면 모드 ';
  const mode=document.createElement('select');mode.setAttribute('aria-label','화면 모드');
  mode.innerHTML='<option value="auto">자동</option><option value="black">블랙</option><option value="white">화이트</option>';
  mode.value=localStorage.getItem('ccnc-simulator-ui-mode')||'auto';
  const applyMode=()=>{localStorage.setItem('ccnc-simulator-ui-mode',mode.value);const t=document.querySelector('#theme');const light=screen.classList.contains('light');
    if(t)t.disabled=false;if((mode.value==='black'&&light)||(mode.value==='white'&&!light))t?.click();if(t)t.disabled=mode.value!=='auto';};
  mode.addEventListener('change',applyMode);setTimeout(applyMode,0);modeLabel.append(mode);
  controls.append(button,talk,uiLabel,noticeLabel,styleLabel,drawerLabel,modeLabel);screen.append(overlay);
})();
