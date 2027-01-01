#!/bin/bash
cd "$(dirname "$0")/.."
P=me.aap.fermata.auto.vedatapp
adb root >/dev/null; sleep 3; adb wait-for-device; adb logcat -G 16M; adb shell settings put global hide_error_dialogs 1; adb shell settings put secure immersive_mode_confirmations confirmed; sleep 22
info() { adb shell dumpsys package $P | grep -E 'versionCode|versionName|firstInstallTime|lastUpdateTime' | sed "s/^ */SONUC $1 /"; }
put() { adb install --no-streaming $2 apk$1/*.apk | tail -1 | sed "s/^/SONUC kurulum $1 $2: /"; }
case $MODE in
guncelleme) put $ONCE -g; info $ONCE; timeout 500 python3 apk-inceleme/ui.py v275; adb shell am force-stop $P; put 278 -r; info 278; timeout 500 python3 apk-inceleme/ui.py v278;;
tam) put 277 -g; timeout 800 python3 surum278/tam.py v277 hazirla; adb shell am force-stop $P; put 278 -r; info 278; timeout 1500 python3 surum278/tam.py v278 tam; timeout 400 python3 surum278/tam.py v278 duzen;;
iz) put 278 -g; timeout 1700 python3 surum278/iz.py v278 32;;
acilis) for v in $SIRA; do put $v -g; sleep 20; timeout 1000 python3 surum278/acilis.py v$v; adb uninstall $P; done;;
izin) for v in $SIRA; do put $v -g; timeout 1000 python3 surum278/izin.py v$v; adb uninstall $P; sleep 10; done;;
kadraj) for v in 277 278; do put $v -g; timeout 1200 python3 surum278/kadraj.py $v; done;;
zaman) put 278 -g; timeout 1700 python3 surum278/zaman.py ${SIRA:-kucuk}; timeout 300 python3 duzelt278/kayit.py | sed 's/^/SONUC /';;
y-iz2) put $SIRA -g; for k in 1 2; do timeout 1400 python3 surum278/iz.py v$SIRA 32; done;;
y-panel278) adb shell mkdir -p /sdcard/Music /sdcard/Movies; adb push DenemeSarkisi.mp3 "/sdcard/Music/Deneme Sarkisi.mp3"; adb push "Deneme Video.mp4" "/sdcard/Movies/Deneme Video.mp4"
  adb shell content call --uri content://media --method scan_volume --arg external_primary >/dev/null; put $SIRA -g; timeout 700 python3 surum278/tam.py v$SIRA bolum; timeout 1500 python3 surum278/panel.py v$SIRA;;
y-yenimi) timeout 1500 python3 surum278/yenimi.py;;
y-hiz) timeout 3000 python3 surum278/hizli.py hiz $SIRA;;
y-275) put 275 -g; info 275; put 281 -r; info 281;;
y-selam2) put 281 -g; timeout 1500 python3 surum278/selam2.py;;
y-selam) put 281 -g; timeout 1500 python3 surum278/selam.py;;
y-islev) adb shell mkdir -p /sdcard/Music; adb push DenemeSarkisi.mp3 "/sdcard/Music/Deneme Sarkisi.mp3"; adb shell content call --uri content://media --method scan_volume --arg external_primary >/dev/null; put 281 -g; timeout 2400 python3 surum278/hizli.py islev;;
y-cevrimdisi) put 280 -g; timeout 2400 python3 surum278/hizli.py cevrimdisi;;
y-iz) put 281 -g; timeout 1700 python3 surum278/iz.py v281 32;;
y-panel) adb shell mkdir -p /sdcard/Music /sdcard/Movies; adb push DenemeSarkisi.mp3 "/sdcard/Music/Deneme Sarkisi.mp3"; adb push "Deneme Video.mp4" "/sdcard/Movies/Deneme Video.mp4"
  adb shell content call --uri content://media --method scan_volume --arg external_primary >/dev/null; put 281 -g; timeout 1500 python3 surum278/panel.py v280; timeout 700 python3 surum278/tam.py v281 bolum;;
y-kadraj) for v in 280 281; do put $v -g; timeout 1200 python3 surum278/kadraj.py $v; done;;
y-yeni) put 281; timeout 300 python3 surum278/yeni.py;;
taze) put 278 -g; timeout 1500 python3 surum278/taze.py;;
panel) adb shell mkdir -p /sdcard/Music /sdcard/Movies; adb push DenemeSarkisi.mp3 "/sdcard/Music/Deneme Sarkisi.mp3"; adb push "Deneme Video.mp4" "/sdcard/Movies/Deneme Video.mp4"
  adb shell content call --uri content://media --method scan_volume --arg external_primary >/dev/null; put 278 -g; timeout 1500 python3 surum278/panel.py v278; timeout 700 python3 surum278/tam.py v278 bolum;;
yenikurulum) put 278; timeout 300 python3 surum278/yeni.py;;
esac
timeout 20 adb logcat -d -b crash | grep -v UiAuto | tail -25 | cut -c1-200 | sed 's/^/COKME /'
true
