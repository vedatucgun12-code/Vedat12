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
# what happens on the host and in the phone, should the emulator go away
adb logcat -v time > /tmp/lc.txt 2>/dev/null &
LC=$!
(while true; do echo "BELLEK $(date +%T) bos=$(free -m | awk '/Mem/{print $7}')MB emulator=$(ps -eo rss,comm --sort=-rss | awk '/qemu|emulator/{print int($1/1024); exit}')MB"; sleep 5; done) > /tmp/mem.txt 2>/dev/null &
MEM=$!
if [ "$MODE" != guncelleme ]; then
  V=${MODE%-*}; [ "$MODE" = mercek ] && V=276
  echo "=== $V tek basina"
  adb install --no-streaming -g apk$V/*.apk
  timeout 1500 python3 apk-inceleme/panel.py v$V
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
echo "--- bellek"; awk 'NR%6==1' /tmp/mem.txt | tail -50; tail -4 /tmp/mem.txt
echo "--- cekirdek"; sudo dmesg | tail -12
echo "--- son logcat"; grep -v 'dumpsys\|Failed to write' /tmp/lc.txt | tail -40 | cut -c1-230
echo "--- cokmeler"; grep -E 'FATAL|F/|F DEBUG|Fatal signal|lowmemorykiller|ANR in' /tmp/lc.txt | tail -25 | cut -c1-230
echo "--- hatalar"
timeout 20 adb logcat -d AndroidRuntime:E DEBUG:F chromium:E '*:S' | tail -60
kill $LC $MEM
true
