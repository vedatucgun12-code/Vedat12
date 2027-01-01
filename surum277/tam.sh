#!/bin/bash
cd "$(dirname "$0")/.."
P=me.aap.fermata.auto.vedatapp
adb logcat -G 16M; adb shell settings put global hide_error_dialogs 1; sleep 25
put() { adb install --no-streaming $2 apk$1/*.apk | tail -1 | sed "s/^/SONUC kurulum $1 $2: /"; }
case $MODE in
tam*) put 275 -g; timeout 800 python3 surum277/tam.py v275 hazirla; adb shell am force-stop $P; put 277 -r; adb shell dumpsys package $P | grep -E 'versionCode|InstallTime|UpdateTime' | sed 's/^/SONUC /'; timeout 1500 python3 surum277/tam.py v277 tam; timeout 400 python3 surum277/tam.py v277 duzen;;
bolum) adb shell mkdir -p /sdcard/Music; adb push DenemeSarkisi.mp3 /sdcard/Music/; adb shell content call --uri content://media --method scan_volume --arg external_primary >/dev/null
  put 275 -g; timeout 700 python3 surum277/tam.py v275 bolum; put 277 -r; timeout 700 python3 surum277/tam.py v277 bolum;;
kadran*) for v in 275 277; do adb install --no-streaming -r -g apk$v/*.apk | tail -1; timeout 900 python3 surum277/tam.py v$v kadran; done; timeout 500 python3 surum277/tam.py v277 duzen;;
iz*) for v in 275 277; do put $v -g; timeout 700 python3 surum277/tam.py v$v iz; adb uninstall $P; sleep 25; done;;
duzen) put 277 -g; timeout 300 python3 surum277/tam.py v277 izin; timeout 500 python3 surum277/tam.py v277 duzen;;
yuk) for v in 275 277 275 277; do put $v -g; timeout 420 python3 surum277/tam.py v$v yuk; adb uninstall $P; done;;
esac
timeout 20 adb logcat -d -b crash | grep -v UiAuto | tail -20 | cut -c1-200 | sed 's/^/COKME /'
true
