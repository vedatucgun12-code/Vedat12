#!/usr/bin/env bash
# Vedat: checks the APKs built from main. Any failure stops the job, so no draft release is made.
set -euo pipefail
fail() { echo "DOGRULAMA HATASI: $*"; exit 1; }
CERT=9da36d1008c3d589e9a350016e57e438ac31d303f0e993b291c43a0532c9d44d
code=$(grep -Po '(?<=appVersionCode = ")[0-9]+' gradle/libs.versions.toml)
name="2.0.3-$(git rev-parse --short HEAD)"
tools=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
cert_of() { "$tools/apksigner" verify --print-certs "$1" | awk '/certificate SHA-256/{print $NF; exit}'; }

gh release download vedat-21-1 -R "$GITHUB_REPOSITORY" -p vedat-arm64.apk -O /tmp/released.apk
[ "$(cert_of /tmp/released.apk)" = "$CERT" ] || fail "yayindaki 269 sertifikasi beklenenden farkli"
[ -s fermata/build/outputs/mapping/autoRelease/mapping.txt ] || fail "R8 eslem dosyasi yok"
echo "APKINFO R8 calisti"
pip install -q pillow

for abi in arm64:arm64-v8a arm:armeabi-v7a; do
  apk=$(ls dist/${abi%:*}/*.apk)
  lib=${abi#*:}
  badge=$("$tools/aapt" dump badging "$apk")
  head -1 <<<"$badge" | grep -q "name='me.aap.fermata.auto.vedatapp' versionCode='$code' versionName='$name'" \
    || fail "paket adi veya surum yanlis: $(head -1 <<<"$badge")"
  [ "$(cert_of "$apk")" = "$CERT" ] || fail "imza farkli ($lib)"

  list=$(unzip -Z1 "$apk")
  grep -q "^lib/$lib/libmaplibre.so$" <<<"$list" || fail "MapLibre yerel kutuphanesi yok ($lib)"
  for f in fermata/src/main/assets/vedat/*; do
    unzip -p "$apk" "assets/vedat/$(basename "$f")" | cmp -s - "$f" || fail "APK icindeki $(basename "$f") kaynaktan farkli"
  done

  dump=$("$tools/aapt2" dump resources "$apk")
  icon=$(awk '$0 ~ /drawable\/vedat_logo$/ {on=1; next} on && /resource 0x/ {exit} on && /\(xxxhdpi\)/ {print $3; exit}' <<<"$dump")
  [ -n "$icon" ] || fail "yeni simge APK icinde yok"
  unzip -p "$apk" "$icon" > /tmp/icon.png
  python3 -c 'import sys;from PIL import Image,ImageChops;a,b=(Image.open(p).convert("RGBA") for p in sys.argv[1:]);sys.exit(a.size!=b.size or ImageChops.difference(a,b).getbbox(alpha_only=False) is not None)' \
    /tmp/icon.png fermata/src/main/res/drawable-xxxhdpi/vedat_logo.png || fail "APK icindeki simge farkli"

  echo "APKINFO $lib dosya=$(basename "$apk") boyut=$(stat -c %s "$apk") sha256=$(sha256sum "$apk" | cut -d' ' -f1)"
  head -1 <<<"$badge" | sed "s/^/APKINFO $lib /"
  echo "APKINFO $lib imza=$CERT (269 ile ayni) sayfalar=kaynakla-ayni simge=yeni maplibre=var"
done
