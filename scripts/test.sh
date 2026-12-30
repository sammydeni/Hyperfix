#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
d=$(mktemp -d)
trap 'rm -rf -- "$d"' EXIT
javac --release 17 -encoding UTF-8 -d "$d" app/src/main/java/app/hyperfix/android/{Report,Shots,AiMapping,PowerShortcut,HardwareKey,Gestures,Discharge,FcmStatus,FcmPolicy,ProfileRules,SessionRules,DebugShutdown,AutoRules,CircleCheck,PauseRules,FcmHistory,SessionStats,FcmGuard,Monet,KeyActions,AlarmList}.java tests/{Check,GestureCheck,CircleTest,PauseTest,ProfileTest,SessionTest}.java
# Same file set as ./unita fcm-status: it must compile on its own.
javac --release 17 -encoding UTF-8 -d "$d/fcm" app/src/main/java/app/hyperfix/android/{Report,FcmStatus}.java scripts/FcmCheck.java
awk -f scripts/battery.awk tests/hyperos.txt >"$d/filtered"
if grep -q 'packets over\|UID u0a432:' "$d/filtered"; then exit 1; fi
java -cp "$d" app.hyperfix.android.Check tests/hyperos.txt "$d/filtered"
echo "Test di consumi, tasto AI e diagnostica FCM superati su dati simulati."
sdk=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}
aapt="$sdk/build-tools/34.0.0/aapt2"
if [[ -x "$aapt" && -r "$sdk/platforms/android-35/android.jar" ]]; then
 for part in base split other; do
  package=app.hyperfix.fixture
  extra=''
  if [[ $part == other ]]; then package=app.hyperfix.other; fi
  if [[ $part == split ]]; then extra='split="config.it"'; fi
  echo "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\" package=\"$package\" $extra android:versionCode=\"1\"><application android:hasCode=\"false\"/></manifest>" >"$d/AndroidManifest.xml"
  "$aapt" link -I "$sdk/platforms/android-35/android.jar" --manifest "$d/AndroidManifest.xml" -o "$d/$part.apk"
 done
 javac --release 17 -encoding UTF-8 -d "$d" app/src/main/java/app/hyperfix/android/ApkSet.java tests/ApkCheck.java
 java -cp "$d" app.hyperfix.android.ApkCheck "$d"
else
 echo "Test APK saltati, servono SDK 35 e Build Tools 34.0.0."
fi
