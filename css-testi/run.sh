#!/bin/bash
cd "$(dirname "$0")/.."
(cd css-www && python3 -m http.server 8000 >/dev/null 2>&1) &
SRV=$!
adb shell settings put global hide_error_dialogs 1
adb shell pm list packages | grep -E 'webview|chrome'
sleep 15
show() {
  adb shell am force-stop org.chromium.webview_shell
  adb shell am start -n org.chromium.webview_shell/.WebViewBrowserActivity -a android.intent.action.VIEW -d "http://10.0.2.2:8000/$1/home.html" >/dev/null 2>&1
  sleep ${2:-9}
  if timeout 15 adb shell echo canli 2>/dev/null | grep -q canli; then echo "SONUC $1 saglam"; else echo "SONUC $1 COKTU | $(grep "^$1 " css-www/liste.txt)"; kill $SRV; exit 0; fi
}
show eski 20
timeout 20 adb exec-out screencap -p > s.png; python3 -c "
from PIL import Image;import base64,io
i=Image.open('s.png').convert('RGB').resize((270,600));b=io.BytesIO();i.save(b,'JPEG');s=base64.b64encode(b.getvalue()).decode()
[print('IMG eski',k//2000,s[k:k+2000]) for k in range(0,len(s),2000)]"
if [ "$PART" = tam ]; then for k in 1 2 3 4; do show tam 15; done
else n=0; for k in $(cut -d' ' -f1 css-www/liste.txt); do [ $((n % 5)) = "$PART" ] && show $k; n=$((n+1)); done; fi
kill $SRV
true
