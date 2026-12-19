#!/bin/sh
# Installs the release build on the running emulator and fails if it doesn't stay open. Only this build goes through R8.
set -e
app=io.github.advaithsrinivas05.banyan
apk=app/build/outputs/apk/foss/release/app-foss-release-unsigned.apk
sign=$(ls "$ANDROID_HOME"/build-tools/*/apksigner | tail -1)
# Any key will do here; the real one is only for releases.
rm -f test.jks
keytool -genkeypair -keystore test.jks -storepass android -alias test -keyalg RSA -validity 2 -dname CN=test
"$sign" sign --ks test.jks --ks-pass pass:android --out release.apk "$apk"
adb install release.apk
adb logcat -c
adb shell am start -W -n "$app/.MainActivity"
sleep 10
adb logcat -d -b crash > crash.txt
if [ -z "$(adb shell pidof $app)" ] || grep -q "Process: $app" crash.txt; then
  cat crash.txt
  exit 1
fi
echo "The release build opened and stayed open"
