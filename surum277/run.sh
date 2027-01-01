#!/bin/bash
cd "$(dirname "$0")/.."
P=me.aap.fermata.auto.vedatapp
adb logcat -G 16M; adb shell settings put global hide_error_dialogs 1; sleep 30
info() { adb shell dumpsys package $P | grep -E 'versionCode|versionName|firstInstallTime|lastUpdateTime|primaryCpuAbi' | sed "s/^ */SONUC $1 /"; }
put() { adb install --no-streaming $2 apk$1/*.apk | tail -1 | sed "s/^/SONUC kurulum $1 $2: /"; }
case $MODE in
guncelleme)
  put 275 -g; info 275; timeout 500 python3 apk-inceleme/ui.py v275; timeout 1000 python3 surum277/harita.py v275
  adb shell am force-stop $P; put 277 -r; info 277
  timeout 120 python3 surum277/duzen.py; timeout 500 python3 apk-inceleme/ui.py v277; timeout 1100 python3 surum277/harita.py v277;;
harita) put 277 -g; info 277; timeout 1100 python3 surum277/harita.py v277;;
panel)
  adb shell mkdir -p /sdcard/Music /sdcard/Movies
  adb push DenemeSarkisi.mp3 "/sdcard/Music/Deneme Sarkisi.mp3"; adb push "Deneme Video.mp4" "/sdcard/Movies/Deneme Video.mp4"
  adb shell content call --uri content://media --method scan_volume --arg external_primary >/dev/null
  put 277 -g; timeout 1500 python3 surum277/panel.py v277; timeout 300 python3 surum277/bolumler.py;;
acilis-a) put 275 -g; sleep 20; timeout 1000 python3 surum277/acilis.py v275; adb uninstall $P; put 277 -g; sleep 20; timeout 1000 python3 surum277/acilis.py v277;;
acilis-b) put 277 -g; sleep 20; timeout 1000 python3 surum277/acilis.py v277; adb uninstall $P; put 275 -g; sleep 20; timeout 1000 python3 surum277/acilis.py v275;;
esac
echo "--- cokmeler"; timeout 20 adb logcat -d -b crash | tail -40 | cut -c1-200 | sed 's/^/COKME /'
true
