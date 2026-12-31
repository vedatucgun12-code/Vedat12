#!/bin/bash
# runs on the emulator: phase 1 with internet, phase 2 in a new process without any network
cd "$(dirname "$0")"
P=me.aap.fermata.vedattest
T=me.aap.fermata.addon.web.VedatDeviceTest
adb logcat -G 16M
# the emulator launcher sometimes stops answering: keep its dialog off the screenshots
adb shell settings put global hide_error_dialogs 1
adb install -g -r build/outputs/apk/debug/vedattest-debug.apk
adb install -g -r build/outputs/apk/androidTest/debug/vedattest-debug-androidTest.apk
adb shell appops set $P android:mock_location allow
adb shell settings put secure location_mode 3
adb shell input keyevent 82
adb logcat -c
phase() {
	echo "=== $1"
	adb shell am instrument -w -e class $T#$1 $P.test/androidx.test.runner.AndroidJUnitRunner | tee $1.txt
	adb logcat -d -s VEDATTEST:I | sed 's/^.*VEDATTEST: //'
	echo "--- app errors"
	adb logcat -d -s VEDATAPP:E AndroidRuntime:E Mbgl:W 'Mbgl-HttpRequest:S' | tail -40
	adb logcat -c
}
phase phase1
adb shell am force-stop $P
adb shell svc wifi disable
adb shell svc data disable
adb shell cmd connectivity airplane-mode enable
sleep 8
phase phase2
grep -q '^OK (1 test)' phase1.txt && grep -q '^OK (1 test)' phase2.txt
