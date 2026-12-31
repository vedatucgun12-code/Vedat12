#!/bin/bash
cd "$(dirname "$0")/.."
adb root; sleep 3; adb wait-for-device
adb shell settings put global hide_error_dialogs 1
adb install --no-streaming -g apk/*.apk
sleep 20
timeout 900 python3 acilis-olcum/olc.py
timeout 200 python3 acilis-olcum/iz.py
true
