#!/bin/sh
set -eu

app_id='com.rollinkxx.chatgptglass'
apk_directory='app/build/outputs/apk/release'
release_apk=''

if [ -d "$apk_directory" ]; then
    release_apk=$(find "$apk_directory" -type f -name '*.apk' -print | LC_ALL=C sort | sed -n '1p')
fi

if [ -z "$release_apk" ] || [ ! -s "$release_apk" ]; then
    echo "::error::No release APK found under $apk_directory." >&2
    if [ -d app/build/outputs ]; then
        find app/build/outputs -maxdepth 6 -type f \
            \( -name '*.apk' -o -name 'output-metadata.json' \) -print >&2 || true
    fi
    exit 1
fi

printf 'Installing minified release APK: %s\n' "$release_apk"
adb install -r "$release_apk"
adb logcat -c
adb shell monkey -p "$app_id" 1

attempt=0
process_id=''
while [ "$attempt" -lt 20 ]; do
    process_id=$(adb shell pidof "$app_id" 2>/dev/null || true)
    if [ -n "$process_id" ]; then
        break
    fi
    attempt=$((attempt + 1))
    sleep 1
done

if [ -z "$process_id" ]; then
    echo "::error::The minified release app process did not start." >&2
    adb logcat -d -t 3000 >&2 || true
    exit 1
fi

sleep 8
adb shell pidof "$app_id"
activity_state=$(adb shell dumpsys activity activities | grep -E 'mResumedActivity|topResumedActivity' || true)
printf '%s\n' "$activity_state"
if ! printf '%s\n' "$activity_state" | grep -F '.MainActivity' >/dev/null; then
    echo "::error::MainActivity is not the resumed activity after launch." >&2
    exit 1
fi

if adb logcat -d -t 3000 | grep -E 'FATAL EXCEPTION|Process: com\\.rollinkxx\\.chatgptglass'; then
    echo '::error::The minified release app logged a fatal exception.' >&2
    exit 1
fi

printf 'Minified release APK installed, resumed, and remained running on API 35 emulator.\n'
