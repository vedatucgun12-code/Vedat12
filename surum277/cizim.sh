#!/bin/bash
cd "$(dirname "$0")/.."
adb shell settings put global hide_error_dialogs 1; sleep 25
echo "SONUC ekran surucusu: $(adb shell dumpsys SurfaceFlinger | grep -m1 GLES | cut -c1-200)"; echo "SONUC abi: $(adb shell getprop ro.product.cpu.abilist)"
for v in 275 277; do adb install --no-streaming -r -g apk$v/*.apk | tail -1; timeout 420 python3 surum277/cizim.py v$v; done
true
