#!/usr/bin/env bash
# Installs the debug APK on the running emulator and screenshots both widget styles.
# Always writes shoot.log (with crash logs) so a failure can be diagnosed from CI artifacts.
exec > shoot.log 2>&1
set -x
APK=app/build/outputs/apk/debug/app-debug.apk
adb install -r "$APK" || exit 1
adb shell pm grant dev.sunsetclock android.permission.ACCESS_COARSE_LOCATION
adb logcat -c
for w in clock:a stacked:b outfit250:c outfit300:d; do
  style=${w%%:*}; tag=${w##*:}
  adb shell am force-stop dev.sunsetclock
  adb shell am start -W -n dev.sunsetclock/.PreviewActivity --es widget "$style"
  sleep 10
  adb exec-out screencap -p > "preview-$tag.png"
done
adb logcat -d -b crash > crash.log
adb logcat -d -s AndroidRuntime:E System.err:W > runtime.log
ls -la preview-*.png
[ -s preview-a.png ] && [ -s preview-b.png ]
