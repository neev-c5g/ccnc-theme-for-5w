(() => {
  const samples = {
  "off": ["꺼짐", "Media Off", "", null, null],
  "bluetooth": ["블루투스 오디오", "새벽 산책", "예시 아티스트", "./split-assets/glass-tide.svg", "./split-assets/bluetooth-source.png"],
  "carplay": ["Apple CarPlay", "유리빛 파도", "해안선", "./split-assets/glass-tide.svg", "./split-assets/carplay-mark.svg"],
  "android_auto": ["Android Auto", "도시의 일몰", "저녁선", "./split-assets/city-sunset.svg", "./split-assets/android_auto-mark.svg"],
  "genie": [
    "지니뮤직",
    "한강의 오후",
    "예시 아티스트",
    "./split-assets/city-sunset.svg",
    "./split-assets/genie-source.png"
  ],
  "melon": ["멜론", "초록빛 거리", "예시 아티스트", "./split-assets/glass-tide.svg", "./split-assets/widget-melon.png"],
  "fm": [
    "FM 라디오",
    "FM 89.1",
    "KBS 2FM (Cool FM)",
    "./split-assets/fm-art.png",
    "./split-assets/fm-source.png"
  ],
  "nature": [
    "자연의 소리",
    "생기 넘치는 숲",
    "",
    "./split-assets/nature-art.png",
    "./split-assets/nature-source.png"
  ]
};
  const screen = document.querySelector('.screen');
  const panel = document.createElement('aside');
  panel.className = 'split-preview';
  panel.setAttribute('aria-label','오른쪽 미디어 위젯');
  screen.append(panel);
  const shadow = panel.attachShadow({mode:'open'});
  shadow.innerHTML = `<style>*{box-sizing:border-box}
    #widget{font-family:"Vehicle HD",sans-serif;font-weight:400;font-synthesis:none;position:relative;width:100%;height:100%;background:#f5f2f0;border-radius:28px;overflow:hidden}
    :host([night]) #widget{background:#20242b}
    :host([pleos]) #widget{background:#fff!important;color:#141414!important}:host([pleos][night]) #widget{background:#131417!important;color:#f4f5f8!important}
    #widget{display:flex;flex-direction:column;align-items:stretch;color:#212b2e}:host([night]) #widget{color:#fff}.source{height:102px;flex-shrink:0;margin:0 36px;display:flex;align-items:center;gap:9px;font-size:27px;font-weight:400;border-bottom:1px solid #8886}#widget .source img{width:75px;height:75px}.now{flex:1;display:flex;justify-content:center;align-items:center;margin:0 48px}.now{flex-direction:column}#widget .album{width:212px;height:212px;border-radius:12px;margin-bottom:20px}.source b,.now strong{font-weight:400}.now strong{font-size:36px}.now span{font-size:25px;opacity:.74}.rail{width:100%;height:9px;margin-top:30px;background:#8885;border-radius:5px}.rail i{display:block;background:#4db5a5;width:26.7%;height:100%;border-radius:inherit}.time{display:flex;justify-content:space-between;width:100%;font-size:21px}.transport{font-size:35px;margin-top:18px;font-weight:400}.transport{width:100%;height:84px;transform:translateY(-15px);display:grid;grid-template-columns:repeat(3,93px);justify-content:center;margin-top:18px}.transport span{display:grid;place-items:center;opacity:1}.transport i{display:block;width:30px;height:30px;background:currentColor;mask:var(--shape) center/contain no-repeat}.transport span:nth-child(2) i{width:31.5px;height:31.5px}.live .time,.live .rail{display:none}.source img{flex:none}.live .transport{margin-top:30px}#widget::after{content:"";position:absolute;left:5px;top:50%;width:6px;height:6px;border-radius:50%;background:#08799c;box-shadow:0 -20px #93a4a6,0 20px #93a4a6;pointer-events:none}:host([night]) #widget::after{background:#80ceef;box-shadow:0 -20px #657680,0 20px #657680}.radio .transport{grid-template-columns:repeat(2,93px)}.radio .transport span:nth-child(2){display:none}#widget .album{object-fit:cover}.source .projection-mark{width:75px;height:75px;flex:none;background:#394348;mask:var(--header-icon) center/64% no-repeat}:host([night]) .projection-mark{background:#e2e7ec}#widget.off .source img,#widget.off .album,#widget.off .rail,#widget.off .transport,#widget.off .time,#widget.off .now>span{display:none}
    #widget.off .now::before{content:"";width:212px;height:212px;background:#485258;mask:url(./split-assets/media-off.svg) center/contain no-repeat}
    :host([night]) #widget.off .now::before{background:#e4edf1}
    .radio .now{display:grid;grid-template-columns:84px 212px 84px;grid-template-rows:212px auto auto;align-content:center;justify-content:center;justify-items:center;column-gap:16px}
    #widget.radio .album{grid-area:1/2;margin:0}
    .radio .now>strong{grid-area:2/1/3/4;margin-top:20px}
    .radio .now>span{grid-area:3/1/4/4}
    .radio .transport{display:contents}
    .radio .transport span:first-child,.radio .transport span:last-child{width:84px;height:84px;align-self:center;transform:translateY(42px)}
    .radio .transport span:first-child{grid-area:1/1}
    .radio .transport span:last-child{grid-area:1/3}
    </style><div id="widget"><div class="source"><span class="projection-mark" aria-hidden="true" hidden></span><img alt=""><b id="sourceName">꺼짐</b></div><section class="now"><img class="album" alt=""><strong>Media Off</strong><span></span><div class="rail"><i></i></div><div class="time"><small>0:51</small><small>3:11</small></div><div class="transport"><span aria-label="이전"><i style="--shape:url(./split-assets/element-2.png)"></i></span><span aria-label="일시정지"><i style="--shape:url(./split-assets/element-3.png)"></i></span><span aria-label="다음"><i style="--shape:url(./split-assets/element-4.png)"></i></span></div></section></div>`;
  const widget = shadow.querySelector('#widget');
  const settings = document.querySelector('#split-controls');
  function layout() {
    const full = settings.elements.bottom.checked;
    const scale = screen.clientWidth / 1920;
    const footerHeight = screen.classList.contains('without-theme') ? 85 : screen.querySelector('footer').getBoundingClientRect().height / scale;
    const cut = settings.elements.rounded.checked;
    const inset = cut ? 12 : 0;
    // Widget size preview (2026-12-15): shrink = extra map margin on the left and top/bottom, right edge stays.
    // [width cut, height cut, centred]: 'chosen' is the chosen size (between current and small, centred).
    const shrink = ({normal:[0,0,0], chosen:[24,20,1], small:[48,40,0], smaller:[96,80,0]})[screen.dataset.widgetSize || 'chosen'] || [0,0,0];
    const sideCut = shrink[2] ? shrink[0] / 2 : 0;
    const top = inset + shrink[1] / 2;
    const width = (cut?616:640) - shrink[0];
    const panelHeight = 720 - (full ? 0 : footerHeight) - 2 * inset - shrink[1];
    panel.style.cssText = `position:absolute;z-index:1;transform-origin:top right;transform:scale(${scale});right:calc(${(inset+sideCut)*scale}px + var(--screen-rail, 0%));top:${top*scale}px;width:calc(${width}px - var(--panel-rail, 0px));height:${panelHeight}px`;
    screen.style.setProperty('--panel-gap',inset*scale+'px');
    screen.style.setProperty('--panel-left',((1920-inset-sideCut-width)*scale)+'px');
    screen.style.setProperty('--panel-middle',((top+panelHeight/2)*scale)+'px');
    widget.style.borderRadius = cut ? 'var(--ui-corner,10px)' : '0'; // 스타일 선택(ccNC 10px · Pleos 24px)로 통일(2026-12-16)
    const sheet = screen.querySelector('.sheet');
    panel.hidden = !settings.elements.panelActive.checked || screen.classList.contains("without-split") || (!settings.elements.openPanel.checked && widget.dataset.page!=='phone') || (!sheet.hidden && !sheet.classList.contains('apps-sheet'));
    panel.toggleAttribute('night',!screen.classList.contains('light'));
    panel.toggleAttribute('pleos',screen.classList.contains('style-pleos')); // Pleos 확정 색(2026-12-16)
  }
  function source() {
    const key = settings.elements.source.value;
    const [label,title,artist,art,badge] = samples[key];
    const off = key === 'off';
    widget.classList.toggle('off', off);
    screen.classList.toggle('media-off', off);
    widget.classList.toggle('live',key==='fm'||key==='nature');
    widget.classList.toggle('radio',key==='fm');
    const times = shadow.querySelectorAll('.time small');
    const [elapsed, duration] = ({
      bluetooth: [3, 193], carplay: [67, 222], android_auto: [92, 245]
    })[key] || [51, 191];
    const timestamp = seconds => Math.floor(seconds / 60) + ':' + String(seconds % 60).padStart(2, '0');
    times[0].textContent = timestamp(elapsed);
    times[1].textContent = timestamp(duration);
    shadow.querySelector('.rail i').style.width = (100 * elapsed / duration) + '%';
    const projection = key === 'carplay' || key === 'android_auto';
    const monochromeHeader = projection || key === 'bluetooth';
    const barMark = screen.querySelector('.track .projection-mark');
    const headerMark = shadow.querySelector('.source .projection-mark');
    screen.style.setProperty('--projection-icon', projection ? 'url("' + badge + '")' : 'none');
    headerMark.style.setProperty('--header-icon',projection?'url("./split-assets/widget-'+key+'.png")':key==='bluetooth'?'url("'+badge+'")':'none');
    barMark.style.backgroundColor=projection?'var(--bar-carplay-ink,white)':'';
    headerMark.style.backgroundColor=monochromeHeader?'var(--widget-carplay-ink,white)':'';
    headerMark.style.maskSize=key==='bluetooth'?'contain':'';
    barMark.hidden = !projection;
    headerMark.hidden = !monochromeHeader;
    barMark.setAttribute('aria-label', label);
    const sourceImage = shadow.querySelector('.source img');
    sourceImage.hidden = monochromeHeader || !badge;
    if (!badge) sourceImage.removeAttribute("src");
    if (badge && !projection) sourceImage.src = badge;
    shadow.querySelector('#sourceName').textContent=label;
    if (art) shadow.querySelector('.album').src=art;
    else shadow.querySelector('.album').removeAttribute('src');
    shadow.querySelector('.album').alt=title;
    shadow.querySelector('.now strong').textContent = title;
    shadow.querySelector('.now > span').textContent=artist;
    screen.querySelector('.track b').textContent=title;
    screen.querySelector('.track small').textContent=artist;
    // The captured Bluetooth cover includes dark pixels around its rounded corners.
    const coverSize = key === 'bluetooth' ? '112% auto' : 'cover';
    screen.querySelector('.art').style.background = off ? '' : 'center/' + coverSize + ' no-repeat url(' + art + ')';
  }
  settings.elements.source.addEventListener('change',source);
  settings.addEventListener('change',()=>{source();layout()});
  panel.addEventListener('pointerdown',e=>e.stopPropagation());
  new ResizeObserver(layout).observe(screen);
  new ResizeObserver(layout).observe(screen.querySelector('footer'));
  new MutationObserver(layout).observe(widget,{attributes:true,attributeFilter:['data-page']});
  new MutationObserver(layout).observe(screen,{attributes:true,attributeFilter:['class']});
  new MutationObserver(layout).observe(screen.querySelector('.sheet'),{attributes:true,attributeFilter:['hidden','class']});
  source();layout();
  window.addEventListener('widget-size',layout);
})();
