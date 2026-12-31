#!/bin/bash
# runs on the emulator: 273 first, a map downloaded in it, then 274 over it without uninstalling
cd "$(dirname "$0")/.."
adb logcat -G 16M
echo "=== 273"
adb install --no-streaming -g apk273/*.apk
python3 apk-inceleme/ui.py v273
echo "=== 274 (273 uzerine, silmeden)"
adb shell am force-stop me.aap.fermata.auto.vedatapp
ok=BASARISIZ
for i in 1 2 3; do
  # wait until the emulator's package service answers
  for j in $(seq 1 60); do adb shell pm path android >/dev/null 2>&1 && break; sleep 5; done
  if adb install --no-streaming -r apk274/*.apk; then ok=basarili; break; fi
  echo "deneme $i olmadi"; sleep 30
done
echo "SONUC guncelleme: $ok"
python3 apk-inceleme/ui.py v274
echo "--- hatalar"
adb logcat -d AndroidRuntime:E '*:S' | grep -i -B2 -A8 "vedat\|fermata" | tail -30
true
