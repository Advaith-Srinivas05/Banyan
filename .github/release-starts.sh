#!/bin/sh
# Installs the release build on the running emulator and fails if it doesn't stay open. Only this build goes through R8.
set -e
app=io.github.advaithsrinivas05.banyan
apk=app/build/outputs/apk/foss/release/app-foss-release-unsigned.apk
sign=$(ls "$ANDROID_HOME"/build-tools/*/apksigner | tail -1)
"$sign" sign --ks "$HOME/.android/debug.keystore" --ks-pass pass:android --out release.apk "$apk"
adb install release.apk
adb logcat -c
adb shell am start -W -n "$app/.MainActivity"
sleep 10
if [ -z "$(adb shell pidof $app)" ]; then
  adb logcat -d -b crash
  exit 1
fi
