#!/usr/bin/env bash
set -eu
test "$(adb shell getprop ro.kernel.qemu | tr -d '\r')" = 1
app=br.com.tvaberta.familia10
function launchGuide(){
    adb shell am start -W -n "$app/br.com.nexustv.MainActivity"
}
function readScreen(){
    sleep 1
    adb shell rm -f /sdcard/guide.xml
    adb shell uiautomator dump /sdcard/guide.xml
    adb exec-out cat /sdcard/guide.xml >/tmp/tv.xml
    python3 - <<'PY'
import xml.etree.ElementTree as X
print([n.get('text') for n in X.parse('/tmp/tv.xml').iter('node') if n.get('text')][:42])
PY
}
function waitForLabel(){
    for attempt in 1 2 3 4 5 6 7 8 9 10; do
        readScreen
        if grep -q "$1" /tmp/tv.xml; then return 0; fi
    done
    return 1
}
function shot(){
    adb exec-out screencap -p >/tmp/tv.png
    java -Djava.awt.headless=true scripts/Shot.java /tmp/tv.png "$1"
}
adb shell settings put secure immersive_mode_confirmations confirmed
adb shell wm dismiss-keyguard
adb shell wm size 1280x720
adb shell wm density 213
launchGuide
waitForLabel "Ao vivo"
adb shell input keyevent KEYCODE_DPAD_CENTER
sleep 5
waitForLabel 'TV Gazeta'
for attempt in 1 2 3 4; do
    if ! grep -q 'Atualizando canais' /tmp/tv.xml; then break; fi
    readScreen
done
shot TV
grep -q "Filmes" /tmp/tv.xml
grep -q "Jogos" /tmp/tv.xml
grep -q "Ao vivo" /tmp/tv.xml
grep -q 'TV Globo' /tmp/tv.xml
if grep -Eqi 'Sintonizar canais|Buscar Globo|Rede Minas|Band Minas' /tmp/tv.xml; then exit 1; fi
for i in {1..6}; do adb shell input keyevent KEYCODE_DPAD_DOWN; sleep 0.45; done
waitForLabel 'TV Brasil'
for i in {1..6}; do adb shell input keyevent KEYCODE_DPAD_DOWN; sleep 0.45; done
waitForLabel 'GloboNews'
grep -q 'SporTV' /tmp/tv.xml
grep -q 'Globo Minas' /tmp/tv.xml
adb shell input keyevent KEYCODE_2
sleep 2
adb shell input keyevent KEYCODE_BACK
waitForLabel 'Lista de canais'
sleep 1
adb shell input keyevent KEYCODE_DPAD_RIGHT
waitForLabel '★'
adb shell input keyevent KEYCODE_DPAD_CENTER
readScreen
if grep -q 'Lista de canais' /tmp/tv.xml; then exit 1; fi
adb shell input keyevent KEYCODE_BACK
waitForLabel 'Lista de canais'
for key in LEFT RIGHT CENTER; do adb shell input keyevent KEYCODE_DPAD_$key; sleep 0.45; done
waitForLabel "Favoritos"
grep -q "Lista de canais" /tmp/tv.xml && exit 1 || true
grep -q 'SBT' /tmp/tv.xml
adb shell input keyevent KEYCODE_BACK
waitForLabel 'Lista de canais'
for key in LEFT LEFT CENTER; do
    adb shell input keyevent KEYCODE_DPAD_$key
    sleep 0.5
done
waitForLabel "Brazuca • TV aberta"
grep -q "Vikings" /tmp/tv.xml
grep -q "SBT" /tmp/tv.xml
if grep -q "TV Brasil" /tmp/tv.xml; then exit 1; fi
adb shell input keyevent KEYCODE_BACK
waitForLabel 'Lista de canais'
for key in LEFT UP RIGHT RIGHT CENTER; do
    adb shell input keyevent KEYCODE_DPAD_$key
    sleep 0.45
done
waitForLabel 'Big Buck Bunny'
grep -q 'Filmes' /tmp/tv.xml
for key in RIGHT CENTER RIGHT CENTER; do
    adb shell input keyevent KEYCODE_DPAD_$key
    sleep 0.6
done
waitForLabel "Episódios dublados"
grep -q "Episódios completos" /tmp/tv.xml
if grep -q 'Lista de canais' /tmp/tv.xml; then exit 1; fi
adb shell am force-stop "$app"
adb shell wm size 720x1280
adb shell wm density 320
launchGuide
waitForLabel "Ao vivo"
adb shell input keyevent KEYCODE_DPAD_CENTER
sleep 2
waitForLabel 'Lista de canais'
grep -q '★' /tmp/tv.xml
shot PHONE
point=$(python3 - <<'PY'
import re,xml.etree.ElementTree as X
n=next(e for e in X.parse('/tmp/tv.xml').iter('node') if e.get('text')=='Tela cheia')
l,t,r,b=map(int,re.findall(r'\d+',n.get('bounds')))
assert r>l and b>t
print((l+r)//2,(t+b)//2)
PY
)
adb shell input tap $point
readScreen
if grep -q 'Lista de canais' /tmp/tv.xml; then exit 1; fi
adb shell input keyevent KEYCODE_BACK
waitForLabel 'Lista de canais'
point=$(python3 - <<'PY'
import re,xml.etree.ElementTree as X
n=next(e for e in X.parse('/tmp/tv.xml').iter('node') if e.get('text')=='Jogos')
l,t,r,b=map(int,re.findall(r'\d+',n.get('bounds')))
assert r>l and b>t
print((l+r)//2,(t+b)//2)
PY
)
adb shell input tap $point
waitForLabel 'MINHA LISTA'
grep -q 'partidas' /tmp/tv.xml
