#!/bin/bash
# what the two APKs say about themselves: name, signature, processor, Android Auto parts, and that the pages inside are those of the source
T=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
for v in 277 278; do a=$(ls apk$v/*.apk)
  $T/aapt dump badging $a | grep -E '^(package|sdkVersion|minSdk|targetSdk|native-code)' | sed "s/^/SONUC $v /"
  $T/apksigner verify --verbose --print-certs $a | grep -E 'Verified using|certificate SHA-256' | sed "s/^/SONUC $v /"
  $T/zipalign -c -P 16 4 $a >/dev/null && echo "SONUC $v hizalama 16KB tamam" || { $T/zipalign -c 4 $a && echo "SONUC $v hizalama 4 tamam"; }
  $T/aapt dump xmltree $a AndroidManifest.xml | grep -vE 'versionCode|versionName' > m$v.txt
  $T/aapt dump permissions $a | sort > p$v.txt
  unzip -Z1 $a | grep '^lib/' | sort > l$v.txt; done
diff m277.txt m278.txt > /dev/null && echo "SONUC manifest (Android Auto hizmetleri, izinler) 277 ile AYNI" || { echo "SONUC manifest FARKLI"; diff m277.txt m278.txt | head -20 | sed 's/^/SONUC /'; }
diff p277.txt p278.txt >/dev/null && echo "SONUC izinler ayni"; diff l277.txt l278.txt >/dev/null && echo "SONUC yerel kutuphaneler ayni"
grep -cE 'gms.car|androidx.car|CATEGORY_PROJECTION' m278.txt | sed 's/^/SONUC araba girdisi: /'
n=0; for f in fermata/src/main/assets/vedat/*; do unzip -p apk278/*.apk "assets/vedat/$(basename $f)" | cmp -s - $f && n=$((n+1)) || echo "SONUC FARKLI DOSYA $f"; done; echo "SONUC kaynakla ayni sayfa dosyasi: $n"
