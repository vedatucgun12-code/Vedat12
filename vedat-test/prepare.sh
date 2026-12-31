#!/bin/sh
# copies the app's own sources and pages into the test package
set -e
cd "$(dirname "$0")"
rm -rf build/vedat
mkdir -p build/vedat/java build/vedat/assets/vedat
cp -r ../fermata/src/main/assets/vedat/. build/vedat/assets/vedat/
cp ../fermata/src/main/java/me/aap/fermata/ui/view/VedatMap.java \
	../fermata/src/main/java/me/aap/fermata/ui/view/VedatOffline.java \
	../modules/web/src/main/java/me/aap/fermata/addon/web/VedatDrive.java \
	../modules/web/src/main/java/me/aap/fermata/addon/web/VedatVoice.java build/vedat/java/
# the one change: the download limits become variables, so the test can make them small
sed -i 's/private static final long MAX_TILES/private static long MAX_TILES/' build/vedat/java/VedatOffline.java
grep -q 'private static long MAX_TILES' build/vedat/java/VedatOffline.java
