#!/bin/sh
# Every widget layout may only use views RemoteViews inflates on Android 4.4 (@RemoteView classes);
# anything else shows "위젯 표시 오류" in the split (digital frame, 2026-12-16). Does not touch a vehicle.
set -eu
PROJECT=$(CDPATH= cd -- "$(dirname "$0")/.." && pwd)
python3 - "$PROJECT/app/res/layout" <<'PY'
import sys,glob,xml.etree.ElementTree as ET
ok={'FrameLayout','LinearLayout','RelativeLayout','GridLayout','AnalogClock','Button','Chronometer','ImageButton',
    'ImageView','ProgressBar','TextView','ViewFlipper','ListView','GridView','StackView','AdapterViewFlipper','ViewStub','merge','include'}
bad=[]
for f in sorted(glob.glob(sys.argv[1]+'/widget_*.xml')):
    for e in ET.parse(f).iter():
        tag=e.tag.split('}')[-1]
        if tag not in ok: bad.append(f.split('/')[-1]+': '+tag)
if bad: print('Not allowed in a widget:'); [print('  '+b) for b in bad]; sys.exit(1)
print('Widget layout test passed (%d layouts)'%len(glob.glob(sys.argv[1]+'/widget_*.xml')))
PY
