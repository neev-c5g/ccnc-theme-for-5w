// The browser simulates installation independently of the selected day/night mode.
function setupPaletteSettings(screen, toolbar, splitForm, themeSettings) {
  const storageKey='ccnc-simulator-palettes-v1';
  let preferences={};
  try { preferences=JSON.parse(localStorage.getItem(storageKey))||{}; } catch {}
  const switches=document.createElement('div');
  switches.className='install-switches';toolbar.prepend(switches);
  function switchFor(title,enabled){
    const label=document.createElement('label'),input=document.createElement('input'),state=document.createElement('b');
    input.type='checkbox';input.setAttribute('role','switch');input.setAttribute('aria-label',title);input.checked=enabled;
    state.setAttribute('aria-hidden','true');label.append(input,title,state);switches.append(label);return input;
  }
  const installed=switchFor('ccNC 테마',preferences.installed!==false);
  const splitInstalled=switchFor('분할화면',preferences.splitInstalled!==false);
  const controls={};
  for(const [owner,parent] of [['theme',themeSettings],['split',splitForm]]){
    const group=document.createElement('fieldset');
    group.className='palette-options';
    const legend=document.createElement('legend');
    legend.textContent=(owner==='theme'?'ccNC 테마':'분할 위젯')+' 배경색';
    group.append(legend);parent.append(group);
    for(const mode of ['light','dark']){
      const key=owner+'-'+mode;
      const label=document.createElement('label');
      label.className='option-row';label.textContent=mode==='light'?'라이트 모드 ':'블랙 모드 ';
      const select=document.createElement('select');
      select.name=key;
      for(const [value,title] of [['ccnc','ccNC'],['5w','5W'],['pleos','Pleos'],['custom','유저 커스텀'],...(owner==='split'?[['linked','ccNC 테마와 연동']]:[])]){
        select.add(new Option(title,value));
      }
      select.value=preferences[key];
      if(select.selectedIndex<0)select.value='ccnc';
      const color=document.createElement('input');
      color.type='color';color.setAttribute('aria-label',label.textContent+'커스텀 색상');
      color.value=preferences[key+'-color']||(mode==='light'?'#45545f':'#20242b');
      label.append(select);group.append(label);const swatch=document.createElement('label');swatch.className='option-row';swatch.textContent='커스텀 색상';swatch.append(color);group.append(swatch);
      controls[key]={select,color};
      select.onchange=color.oninput=()=>{preferences[key]=select.value;preferences[key+'-color']=color.value;update();save()};
    }
  }
  const colors={'샌드':'#ffd99c','스카이':'#72d5f5','민트':'#82c0df','라벤더':'#b79af4','로즈':'#f39dad','화이트':'#ffffff'};
  const select=document.createElement('select');select.name='progress-color';
  select.setAttribute('aria-label','재생바 색상');
  for(const [label,value] of Object.entries(colors))select.add(new Option(label,value));
  select.value=Object.values(colors).includes(preferences.progress)?preferences.progress:colors['샌드'];
  const progress=document.createElement('label');
  progress.className='option-row';progress.append('재생바 색상',select);themeSettings.append(progress);
  function applyProgress(){screen.style.setProperty('--progress-color',select.value)}
  select.onchange=()=>{preferences.progress=select.value;applyProgress();save()};
  applyProgress();
  function save(){try{localStorage.setItem(storageKey,JSON.stringify(preferences))}catch{}}
  function luminance(hex){
    const [r,g,b]=[1,3,5].map(i=>parseInt(hex.slice(i,i+2),16)/255)
      .map(v=>v<=.04045?v/12.92:((v+.055)/1.055)**2.4);
    return .2126*r+.7152*g+.0722*b;
  }
  function iconInk(background){return routeInk(background)}
  // Match the vehicle's built-in route-button contrast, including mid-tones
  // for which near-black and white would both fall below 4.5:1.
  function routeInk(background){
    const l=luminance(background), dark=.00772604141432793;
    return (l+.05)/(dark+.05)>=4.5?'#121619':1.05/(l+.05)>=4.5?'#ffffff':'#000000';
  }
  function toHex(channels){return '#'+channels.map(v=>Math.round(v).toString(16).padStart(2,'0')).join('')}
  function circleFor(color){
    const inset=[1,3,5].map(i=>Math.round(parseInt(color.slice(i,i+2),16)*.84));
    const bright=routeInk(toHex(inset))!=='#ffffff';
    return toHex(inset.map(v=>v*.84+(bright?0:255*.16)));
  }
  function update(){
    screen.classList.toggle('without-theme',!installed.checked);
    screen.classList.toggle('without-split',!splitInstalled.checked);
    const splitApp=document.querySelector('#split-settings-app'),themeApp=document.querySelector('#theme-settings-app');
    if(splitApp)splitApp.disabled=!splitInstalled.checked;
    if(themeApp)themeApp.disabled=!installed.checked;
    const mode=screen.classList.contains('light')?'light':'dark';
    for(const [key,{select,color}] of Object.entries(controls)){
      const linked=select.querySelector('[value=linked]');
      if(linked){
        linked.disabled=!installed.checked;
        if(linked.disabled&&select.value==='linked'){select.value='ccnc';preferences[key]='ccnc'}
      }
      color.parentElement.hidden=select.value!=='custom';
    }
    const theme=controls['theme-'+mode].select.value;
    const pleosColor=mode==='light'?'#ffffff':'#131417';
    const custom=installed.checked&&(theme==='custom'||theme==='pleos');
    const themeColor=theme==='pleos'?pleosColor:controls['theme-'+mode].color.value;
    screen.classList.toggle('palette-custom',custom);
    screen.classList.toggle('palette-5w',custom||(installed.checked&&theme==='5w'));
    if(custom){
      const rgb=[1,3,5].map(i=>parseInt(themeColor.slice(i,i+2),16));
      const inset=rgb.map(v=>Math.round(v*.84));
      screen.style.setProperty('--fivew-base',themeColor);
      screen.style.setProperty('--fivew-inset','rgb('+inset.join(',')+')');
      screen.style.setProperty('--fivew-text',routeInk(themeColor));
      screen.style.setProperty('--custom-inset-text',routeInk(toHex(inset)));
    }else{for(const prop of ['--fivew-base','--fivew-inset','--fivew-text','--custom-inset-text'])screen.style.removeProperty(prop)}
    const split=controls['split-'+mode];
    const choice=split.select.value==='linked'?theme:split.select.value;
    const bg=choice==='custom'?(split.select.value==='linked'?themeColor:split.color.value):choice==='pleos'?pleosColor:choice==='5w'?(mode==='light'?'#f5f2f0':'#353638'):null;
    const barBg=custom?themeColor:screen.classList.contains('palette-5w')?(mode==='light'?'#f5f2f0':'#353638'):(mode==='light'?'#50616d':'#26343e');
    const circle=custom?circleFor(themeColor):screen.classList.contains('palette-5w')?(mode==='light'?'#c6cbcb':'#4a4b4c'):'#485969';
    const circleInk=routeInk(circle),navInk=custom?routeInk(barBg):screen.classList.contains('palette-5w')&&mode==='light'?'#212b2e':'#f3f4f1';
    screen.style.setProperty('--route-circle',circle);screen.style.setProperty('--route-circle-ink',circleInk);
    screen.style.setProperty('--route-circle-press',circleInk==='#ffffff'?'#000000':'#ffffff');
    screen.style.setProperty('--route-nav-press',navInk==='#f3f4f1'||navInk==='#ffffff'?'#000000':'#ffffff');
    screen.style.setProperty('--bar-carplay-ink',iconInk(barBg));
    screen.style.setProperty('--widget-carplay-ink',iconInk(bg||(mode==='light'?'#45545f':'#20242b')));
    if(bg){
      const ink=luminance(bg)>.179?'#121619':'#ffffff';
      screen.style.setProperty('--widget-background',bg);screen.style.setProperty('--widget-ink',ink);
    }else{screen.style.removeProperty('--widget-background');screen.style.removeProperty('--widget-ink')}
  }
  splitInstalled.onchange=()=>{preferences.splitInstalled=splitInstalled.checked;update();save()};
  installed.onchange=()=>{preferences.installed=installed.checked;update();save()};
  document.querySelector('#theme').addEventListener('click',update);
  update();
}
