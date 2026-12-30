#!/usr/bin/env bash
# Launch only the installed, locally verified Hyperfix APK. No remote command parameters.
set -euo pipefail
[[ $# == 1 && -f "$1" && -s "$1" ]] || { echo "Supply the matching trusted Hyperfix APK."; exit 1; }
path=$(adb shell pm path --user 0 app.hyperfix.android | tr -d '\r')
[[ $path =~ ^package:(/data/app/[A-Za-z0-9_+=.~/-]+/base[.]apk)$ ]] || { echo "Check the main profile installation."; exit 1; }
apk=${BASH_REMATCH[1]}
local_digest=$(sha256sum -- "$1")
remote_digest=$(adb shell sha256sum "$apk")
[[ ${local_digest%% *} == "${remote_digest%% *}" ]] || { echo "APK mismatch. Launch cancelled."; exit 1; }
exec adb shell -T "CLASSPATH='$apk' /system/bin/app_process /system/bin --nice-name=hyperfix_session app.hyperfix.android.LocalUserService"
