#!/bin/bash
# runs on the emulator: the tested 270 first, then 271 over it, as on the user's phone
cd "$(dirname "$0")/.."
adb logcat -G 16M
adb shell getprop ro.product.cpu.abilist
echo "=== 270"
adb install -g apk270/*.apk
python3 apk-inceleme/ui.py v270
echo "=== 271 (270 uzerine)"
adb install -g -r apk271/*.apk
python3 apk-inceleme/ui.py v271
echo "--- hatalar"
adb logcat -d AndroidRuntime:E '*:S' | grep -i -B2 -A8 "vedat\|fermata" | tail -30
adb logcat -d | grep -i "chromium.*CONSOLE\|Offline map" | tail -20
true
