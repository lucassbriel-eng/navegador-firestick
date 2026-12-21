#!/usr/bin/env bash
# Use only on the disposable emulator provisioned by the navigation job.
set -eu
case "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" in 1) ;; *) exit 1 ;; esac
check_screen() {
    sleep 3
    adb shell rm -f /sdcard/guide.xml
    adb shell uiautomator dump /sdcard/guide.xml
    adb exec-out cat /sdcard/guide.xml > /tmp/guide.xml
    python3 - "$1" <<'PY'
import sys
from xml.etree import ElementTree as ET
rows = [(e.get("text"), e.get("bounds")) for e in ET.parse('/tmp/guide.xml').iter('node') if e.get("text")]
print(rows[:27])
assert any(sys.argv[1] in text for text, bounds in rows), sys.argv[1]
PY
}
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell wm dismiss-keyguard
adb shell wm size 1280x720
adb shell wm density 213
adb shell am start -W -n br.com.tvaberta.guia/br.com.nexustv.MainActivity
sleep 3
check_screen 'Sintonizar canais'
if grep -Eq "Band Minas|Rede Minas" /tmp/guide.xml; then exit 1; fi
adb shell input keyevent KEYCODE_DPAD_CENTER
sleep 1
adb shell dumpsys window | grep -E 'mCurrentFocus|mFocusedApp' || true
check_screen 'Cancelar'
adb shell input keyevent KEYCODE_BACK
sleep 1
adb shell input keyevent KEYCODE_DPAD_DOWN KEYCODE_DPAD_RIGHT
check_screen '★'
adb shell input keyevent KEYCODE_DPAD_UP KEYCODE_DPAD_UP KEYCODE_DPAD_RIGHT
sleep 1
adb shell input keyevent KEYCODE_DPAD_CENTER
check_screen 'TV Cultura'
if grep -q "Sintonizar canais" /tmp/guide.xml; then exit 1; fi
adb shell input keyevent KEYCODE_BACK
adb shell wm size 720x1280
adb shell wm density 320
check_screen 'Sintonizar canais'
if grep -Eq "Band Minas|Rede Minas" /tmp/guide.xml; then exit 1; fi
# Use the actual touch target on the portrait layout.
point=$(python3 - <<'PY'
import re
from xml.etree import ElementTree as ET
label = next(e for e in ET.parse('/tmp/guide.xml').iter('node') if e.get('text') == 'Sintonizar canais')
l,t,r,b = map(int,re.findall(r'\d+',label.get('bounds')))
assert r > l and b > t
print((l+r)//2,(t+b)//2)
PY
)
adb shell input tap $point
check_screen 'Cancelar'
