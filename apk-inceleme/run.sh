#!/bin/bash
# runs on the emulator: 274 first, a map downloaded in it, then 275 over it without uninstalling
cd "$(dirname "$0")/.."
adb logcat -G 16M
# the emulator launcher sometimes stops answering: keep its dialog away from the taps
adb shell settings put global hide_error_dialogs 1
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1
sleep 30
echo "=== 274"
adb install --no-streaming -g apk274/*.apk
python3 apk-inceleme/ui.py v274
echo "=== 275 (274 uzerine, silmeden)"
adb shell am force-stop me.aap.fermata.auto.vedatapp
ok=BASARISIZ
for i in 1 2 3; do
  # wait until the emulator's package service answers
  for j in $(seq 1 60); do adb shell pm path android >/dev/null 2>&1 && break; sleep 5; done
  if adb install --no-streaming -r apk275/*.apk; then ok=basarili; break; fi
  echo "deneme $i olmadi"; sleep 30
done
echo "SONUC guncelleme: $ok"
python3 apk-inceleme/ui.py v275
echo "--- hatalar"
adb logcat -d AndroidRuntime:E '*:S' | grep -i -B2 -A8 "vedat\|fermata" | tail -30
true
