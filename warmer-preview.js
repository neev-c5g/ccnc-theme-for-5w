(() => {
  const layer = document.querySelector('#warmerLayer');
  const heat = '<svg aria-hidden="true" style="background:currentColor;mask:url(./split-assets/hvac-seat-heat.png?v=pleos1) center/contain no-repeat"></svg>';
  const cool = '<svg aria-hidden="true" style="background:currentColor;mask:url(./split-assets/hvac-seat-cool.png?v=pleos1) center/contain no-repeat"></svg>';
  function setLevel(button, level) {
    button.dataset.level = level;
    button.setAttribute('aria-label', button.dataset.label + (level ? ' '+level+'단계' : ' 꺼짐'));
    button.querySelectorAll('i').forEach((bar,i)=>bar.classList.toggle('on',i<level));
  }
  layer.querySelectorAll('.seat-pair').forEach((pair,index)=>{
    for (const name of pair.dataset.seats.split(',')) {
      const seat=document.createElement('div');
      seat.className='climate-seat';
      const label=document.createElement('span');label.textContent=name;seat.append(label);
      for (const mode of index===0?['열선','통풍']:['열선']) {
        const button=document.createElement('button');
        button.type='button';button.className='climate-step '+(mode==='통풍'?'cool':'heat');
        button.dataset.label=(index?'뒷좌석 ':'')+name+' '+mode;
        const maxLevel=index===0?3:2;
        button.innerHTML=(mode==='통풍'?cool:heat)+'<span class="steps" aria-hidden="true">'+'<i></i>'.repeat(maxLevel)+'</span>';
        setLevel(button,0);
        const applyLevel=level=>{
          seat.querySelectorAll('button').forEach(other=>setLevel(other,other===button?level:0));
        };
        button.onclick=()=>applyLevel((Number(button.dataset.level)+maxLevel)%(maxLevel+1));
        button.addEventListener('seat-level',event=>{
          if(Number.isInteger(event.detail)&&event.detail>=0&&event.detail<=maxLevel)applyLevel(event.detail);
        });
        seat.append(button);
      }
      pair.append(seat);
    }
  });
  const wheel=layer.querySelector('.wheel-heat');
  wheel.onclick=()=>{
    const enabled=wheel.getAttribute('aria-pressed')!=='true';
    wheel.setAttribute('aria-pressed',String(enabled));
  };
})();

// 열선 / 통풍 표시 방식을 시뮬레이션 툴바에서도 바로 바꿀 수 있게 (설정 창의 같은 항목과 동기화)
(() => {
  const toggle = document.querySelector('#warmerPreview');
  const source = document.querySelector('select[name=warmerDisplay]');
  if (!toggle || !source || document.querySelector('#warmerDisplayQuick')) return;
  const label = document.createElement('label');
  label.textContent = '열선 / 통풍 표시 ';
  const quick = document.createElement('select');
  quick.id = 'warmerDisplayQuick';
  quick.innerHTML = source.innerHTML;
  quick.value = source.value;
  label.append(quick);
  toggle.after(label);
  quick.addEventListener('change', () => {
    if (source.value === quick.value) return;
    source.value = quick.value;
    source.dispatchEvent(new Event('change', { bubbles: true }));
  });
  source.addEventListener('change', () => { quick.value = source.value; });
})();
