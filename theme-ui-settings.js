// ccNC 테마 설정 앱의 스타일·화면 모드 줄(테마 1.0.7, 설정 앱 1.0.3).
// 분할화면이 있으면 분할화면 설정과 같은 값을 바꾸므로, 페이지의 '스타일'·'화면 모드' 선택과 그대로 연결함.
(function init(tries){
  const dialog=document.querySelector('dialog.vehicle-settings');const mapping=dialog?.querySelector('.mapping');
  const style=document.querySelector('select[aria-label="음성인식 스타일"]'),drawer=document.querySelector('select[aria-label="앱서랍 스타일"]'),mode=document.querySelector('select[aria-label="화면 모드"]');
  if(!mapping||!style||!drawer||!mode){if(tries<50)setTimeout(()=>init(tries+1),100);return;}
  const box=document.createElement('div');box.className='theme-ui-rows';
  const row=(label,source,options)=>{
    const l=document.createElement('label');l.textContent=label+' ';
    const s=document.createElement('select');s.setAttribute('aria-label','테마 설정 '+label);
    s.innerHTML=options.map(([v,t])=>`<option value="${v}">${t}</option>`).join('');
    s.value=source.value;
    s.onchange=()=>{source.value=s.value;source.dispatchEvent(new Event('change',{bubbles:true}));};
    source.addEventListener('change',()=>{s.value=source.value;});
    l.append(s);box.append(l);
  };
  row('앱서랍 스타일',drawer,[['ccnc','ccNC'],['pleos','Pleos']]);
  row('음성인식 스타일',style,[['ccnc','ccNC'],['pleos','Pleos']]);
  row('화면 모드',mode,[['auto','자동 (차량 주야간)'],['black','블랙'],['white','화이트']]);
  mapping.prepend(box);
  const sync=()=>{box.hidden=!dialog.classList.contains('theme-config');};
  new MutationObserver(sync).observe(dialog,{attributes:true,attributeFilter:['class']});sync();
})(0);
