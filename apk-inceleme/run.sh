#!/bin/bash
# runs on the emulator: 271 first, a map downloaded in it, then 272 over it without uninstalling
cd "$(dirname "$0")/.."
adb logcat -G 16M
echo "=== 271"
adb install -g apk271/*.apk
python3 apk-inceleme/ui.py v271
echo "=== 272 (271 uzerine, silmeden)"
adb install -r apk272/*.apk && echo "SONUC guncelleme: basarili" || echo "SONUC guncelleme: BASARISIZ"
python3 apk-inceleme/ui.py v272
echo "--- hatalar"
adb logcat -d AndroidRuntime:E '*:S' | grep -i -B2 -A8 "vedat\|fermata" | tail -30
true
