#!/bin/bash
cd "$(dirname "$0")/.."
adb root; sleep 3; adb wait-for-device
adb shell settings put global hide_error_dialogs 1
if [ "$PART" = apk ]; then
  adb install --no-streaming -g apk/*.apk; sleep 20
  timeout 900 python3 acilis-olcum/olc.py $OLC
  timeout 200 python3 acilis-olcum/iz.py
else sleep 15; timeout 1500 python3 acilis-olcum/ab.py $KIM; fi
true
