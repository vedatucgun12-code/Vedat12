#!/bin/bash
cd "$(dirname "$0")/.."
adb root >/dev/null; sleep 3; adb wait-for-device; adb logcat -G 16M; adb shell settings put global hide_error_dialogs 1; adb shell settings put secure immersive_mode_confirmations confirmed; sleep 20
adb install --no-streaming -g apk277/*.apk | tail -1 | sed 's/^/SONUC kurulum /'
case $MODE in
iz-eski) timeout 1500 python3 duzelt278/iz.py eski 32;;
iz-yeni*) timeout 1500 python3 duzelt278/iz.py yeni 32;;
acilis) sleep 15; timeout 400 python3 duzelt278/acilis.py eski; timeout 300 python3 duzelt278/kayit.py | sed 's/^/SONUC /';;
otur*) timeout 1500 python3 duzelt278/otur.py;;
yuk*) timeout 1500 python3 duzelt278/yuk.py;;
sayfa*) timeout 900 python3 duzelt278/sayfa.py;;
izin*) timeout 1700 python3 duzelt278/izin.py;;
ab*) TABAN=yeni timeout 2400 python3 duzelt278/ab.py yeni kart-golgesiz kart-cizgisiz kart-duzzemin bar-ikisi ustsuz resimsiz yazisiz hepsi;;
esac
adb logcat -d -b crash | tail -15 | cut -c1-180 | sed 's/^/COKME /'
true
