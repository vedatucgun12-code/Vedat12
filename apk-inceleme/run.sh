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
APP=me.aap.fermata.auto.vedatapp
if [ "$MODE" = tek ]; then
  echo "=== 276 tek basina"
  adb install --no-streaming -g apk276/*.apk
  timeout 1500 python3 apk-inceleme/panel.py v276
else
  echo "=== 275"
  adb install --no-streaming -g apk275/*.apk
  timeout 500 python3 apk-inceleme/ui.py v275
  timeout 1200 python3 apk-inceleme/panel.py v275
  echo "=== 276 (275 uzerine, silmeden)"
  adb shell am force-stop $APP
  adb install --no-streaming -r apk276/*.apk && echo "SONUC guncelleme: basarili" || echo "SONUC guncelleme: BASARISIZ"
  timeout 700 python3 apk-inceleme/ui.py v276
fi
echo "--- hatalar"
timeout 20 adb logcat -d AndroidRuntime:E DEBUG:F chromium:E '*:S' | tail -60
true
