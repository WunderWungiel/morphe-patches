#!/bin/bash
# usage: snap.sh name  -> crawl/name.{xml,png}, prints CJK strings
d=/home/wunderwungiel/Projects/morphe-patches/.work/xianyu/translation/crawl
adb shell uiautomator dump /sdcard/s.xml >/dev/null 2>&1
adb pull /sdcard/s.xml $d/$1.xml >/dev/null 2>&1
adb exec-out screencap -p > $d/$1.png
adb shell dumpsys window | grep -oP 'mCurrentFocus=.*' | head -1
python3 -I - "$d/$1.xml" <<'PY'
import sys,re,xml.etree.ElementTree as ET
c=re.compile('[一-鿿]')
seen=set()
for e in ET.parse(sys.argv[1]).iter('node'):
    for a in ('text','content-desc'):
        v=e.get(a)
        if v and c.search(v) and v not in seen:
            seen.add(v); print(a[:2],e.get('class').split('.')[-1],v[:60].replace('\n',' '),e.get('bounds'))
print(len(seen),'cjk strings; total nodes',sum(1 for _ in ET.parse(sys.argv[1]).iter('node')))
PY
