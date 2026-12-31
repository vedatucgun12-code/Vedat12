#!/bin/bash
# runs on the emulator: 275 first, a map downloaded in it, then 276 over it without uninstalling
cd "$(dirname "$0")/.."
adb logcat -G 16M
# the emulator launcher sometimes stops answering: keep its dialog away from the taps
adb shell settings put global hide_error_dialogs 1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1
sleep 30
adb shell mkdir -p /sdcard/Music /sdcard/Movies
adb push DenemeSarkisi.mp3 "/sdcard/Music/Deneme Sarkisi.mp3"
adb push "Deneme Video.mp4" "/sdcard/Movies/Deneme Video.mp4"
adb shell content call --uri content://media --method scan_volume --arg external_primary >/dev/null
echo "=== 275"
adb install --no-streaming -g apk275/*.apk
python3 apk-inceleme/ui.py v275
python3 apk-inceleme/panel.py v275
echo "=== 276 (275 uzerine, silmeden)"
adb shell am force-stop me.aap.fermata.auto.vedatapp
ok=BASARISIZ
for i in 1 2 3; do
  # wait until the emulator's package service answers
  for j in $(seq 1 60); do adb shell pm path android >/dev/null 2>&1 && break; sleep 5; done
  if adb install --no-streaming -r apk276/*.apk; then ok=basarili; break; fi
  echo "deneme $i olmadi"; sleep 30
done
echo "SONUC guncelleme: $ok"
python3 apk-inceleme/panel.py v276
python3 apk-inceleme/ui.py v276
echo "--- hatalar"
adb logcat -d AndroidRuntime:E '*:S' | grep -i -B2 -A8 "vedat\|fermata" | tail -30
true
