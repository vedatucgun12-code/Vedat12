#!/bin/bash
cd "$(dirname "$0")/.."
(cd css-www && python3 -m http.server 8000 >/dev/null 2>/tmp/srv.txt) &
SRV=$!
adb shell settings put global hide_error_dialogs 1
adb shell pm list packages | grep -E 'webview|chrome'
adb shell "echo 'chrome --disable-fre --no-default-browser-check --no-first-run' > /data/local/tmp/chrome-command-line"
adb shell am set-debug-app --persistent com.android.chrome
sleep 15
show() {
  adb shell am force-stop com.android.chrome
  adb shell am start -n com.android.chrome/com.google.android.apps.chrome.Main -a android.intent.action.VIEW -d "http://10.0.2.2:8000/$1/home.html" >/dev/null 2>&1
  sleep ${2:-9}
  if timeout 15 adb shell echo canli 2>/dev/null | grep -q canli; then echo "SONUC $1 saglam yuklendi=$(grep -c "GET /$1/home.html" /tmp/srv.txt)"; else echo "SONUC $1 COKTU | $(grep "^$1 " css-www/liste.txt)"; kill $SRV; exit 0; fi
}
show eski 20
pic() { timeout 20 adb exec-out screencap -p > s.png; python3 css-testi/resim.py $1; }
pic eski
if [ "$PART" = tam ]; then for k in 1 2 3 4; do show tam 15; pic tam$k; done
else n=0; for k in $(cut -d' ' -f1 css-www/liste.txt); do [ $((n % 5)) = "$PART" ] && show $k; n=$((n+1)); done; fi
kill $SRV
true
