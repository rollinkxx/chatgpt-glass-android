#!/bin/sh
set -eu

repo_root=$(CDPATH= cd -- "$(dirname "$0")/../.." && pwd)
temp_root=$(mktemp -d)
trap 'rm -rf "$temp_root"' 0 HUP INT TERM

make_fake_tools() {
    mkdir -p "$1/bin"
    cat > "$1/bin/adb" <<'ADB'
#!/bin/sh
printf '%s\n' "$*" >> "${ADB_CALLS:?}"
case "$*" in
    "shell pidof com.rollinkxx.chatgptglass")
        printf '4321\n'
        ;;
    "shell dumpsys activity activities")
        printf 'mResumedActivity: ActivityRecord{123 u0 com.rollinkxx.chatgptglass/.MainActivity t1}\n'
        ;;
    "logcat -d -t 3000")
        if [ "${ADB_EMIT_CRASH:-no}" = yes ]; then
            printf 'FATAL EXCEPTION: test\\nProcess: com.rollinkxx.chatgptglass\\n'
        fi
        exit 0
        ;;
esac
exit 0
ADB
    cat > "$1/bin/sleep" <<'SLEEP'
#!/bin/sh
exit 0
SLEEP
    chmod +x "$1/bin/adb" "$1/bin/sleep"
}

make_fake_tools "$temp_root"
mkdir -p "$temp_root/workspace/app/build/outputs/apk/release"
printf 'test-apk' > "$temp_root/workspace/app/build/outputs/apk/release/app-release-unsigned.apk"
: > "$temp_root/adb-calls"

(
    cd "$temp_root/workspace"
    PATH="$temp_root/bin:$PATH" \
        ADB_CALLS="$temp_root/adb-calls" \
        sh "$repo_root/.github/scripts/smoke-test-r8-release.sh"
)

grep -F 'install -r app/build/outputs/apk/release/app-release-unsigned.apk' "$temp_root/adb-calls" >/dev/null
grep -F 'shell monkey -p com.rollinkxx.chatgptglass 1' "$temp_root/adb-calls" >/dev/null
grep -F 'shell dumpsys activity activities' "$temp_root/adb-calls" >/dev/null

mkdir -p "$temp_root/empty-workspace"
if (
    cd "$temp_root/empty-workspace"
    PATH="$temp_root/bin:$PATH" \
        ADB_CALLS="$temp_root/adb-calls" \
        sh "$repo_root/.github/scripts/smoke-test-r8-release.sh" >"$temp_root/missing-apk.log" 2>&1
); then
    echo 'Expected the smoke test to reject a missing release APK.' >&2
    exit 1
fi
grep -F 'No release APK found' "$temp_root/missing-apk.log" >/dev/null

mkdir -p "$temp_root/crash-workspace/app/build/outputs/apk/release"
printf 'test-apk' > "$temp_root/crash-workspace/app/build/outputs/apk/release/app-release-unsigned.apk"
if (
    cd "$temp_root/crash-workspace"
    PATH="$temp_root/bin:$PATH" \
        ADB_CALLS="$temp_root/adb-calls" \
        ADB_EMIT_CRASH=yes \
        sh "$repo_root/.github/scripts/smoke-test-r8-release.sh" >"$temp_root/crash.log" 2>&1
); then
    echo 'Expected the smoke test to reject a fatal application exception.' >&2
    exit 1
fi
grep -F 'FATAL EXCEPTION: test' "$temp_root/crash.log" >/dev/null

printf 'Smoke-test helper behavior verified.\n'
