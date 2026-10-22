#!/usr/bin/env bash
# Runs the Maestro flows on a running Android emulator. See .maestro/README.md.
#
#   MAESTRO_SUITE=smoke|regression   flows by tag (default smoke; regression when MAESTRO_SINCE is set)
#   MAESTRO_FLOW=a,b                 explicit flow names, overrides the suite
#   MAESTRO_SINCE=<git-ref>          only flows touched since the ref (see select-flows.sh)
#   FIXTURE_PORT=38765               fixture server port; use a different one per parallel run
#   ANDROID_DEVICE_ID=emulator-5554  target emulator (default: first one attached)
#   MAESTRO_SKIP_BUILD=1             reuse the installed debug app (must have been built for this FIXTURE_PORT)
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
RUN_ID="${GITHUB_RUN_ID:-local}-${GITHUB_RUN_ATTEMPT:-0}-$$-$(date +%s%N)"
ARTIFACT_ROOT="${MAESTRO_ARTIFACT_DIR:-${ROOT}/artifacts/maestro/android/$(date +%Y%m%d-%H%M%S)-${RUN_ID}}"
FIXTURE_PORT="${FIXTURE_PORT:-38765}"
ANDROID_API_URL="http://10.0.2.2:${FIXTURE_PORT}"
APP_ID="com.bookclub.app.debug"
mkdir -p "$ARTIFACT_ROOT"

: "${JAVA_HOME:=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}"
: "${ANDROID_HOME:=$HOME/Library/Android/sdk}"
export JAVA_HOME ANDROID_HOME
export MAESTRO_CLI_NO_ANALYTICS=1
export PATH="$ANDROID_HOME/platform-tools:$PATH"
command -v maestro >/dev/null || { echo "Maestro 2.10.0 is required" >&2; exit 1; }
[[ "$(maestro --version | head -n 1)" == *"2.10.0"* ]] || {
  echo "Expected Maestro 2.10.0" >&2
  maestro --version >&2
  exit 1
}

command -v adb >/dev/null || { echo "Android platform-tools are required" >&2; exit 1; }
ANDROID_DEVICE_ID="${ANDROID_DEVICE_ID:-$(adb devices | awk 'NR > 1 && $2 == "device" {print $1; exit}')}"
[[ -n "$ANDROID_DEVICE_ID" ]] || { echo "No connected Android device/emulator" >&2; exit 1; }
adb -s "$ANDROID_DEVICE_ID" wait-for-device
[[ "$ANDROID_DEVICE_ID" == emulator-* ]] || { echo "Maestro requires a disposable Android emulator" >&2; exit 1; }
[[ "$(adb -s "$ANDROID_DEVICE_ID" shell getprop ro.kernel.qemu | tr -d '\r')" == "1" ]] || {
  echo "Maestro refuses a physical Android device" >&2
  exit 1
}

SELECT_ARGS=()
[[ -z "${MAESTRO_FLOW:-}" ]] || SELECT_ARGS+=(--flow "$MAESTRO_FLOW")
[[ -z "${MAESTRO_SUITE:-}" ]] || SELECT_ARGS+=(--suite "$MAESTRO_SUITE")
[[ -z "${MAESTRO_SINCE:-}" ]] || SELECT_ARGS+=(--since "$MAESTRO_SINCE")
SELECTED_OUT="$("$ROOT/scripts/maestro/select-flows.sh" android ${SELECT_ARGS[@]+"${SELECT_ARGS[@]}"})" \
  || { echo "Maestro flow selection failed" >&2; exit 2; }
FLOWS=()
while IFS= read -r flow; do [[ -z "$flow" ]] || FLOWS+=("$flow"); done <<<"$SELECTED_OUT"
if [[ ${#FLOWS[@]} -eq 0 ]]; then echo "No Maestro flows selected for android" >&2; exit 2; fi
ACCOUNT_EXPORT_FLOW=0
for flow in "${FLOWS[@]}"; do
  [[ "${flow##*/}" != "account.data-export.yaml" ]] || ACCOUNT_EXPORT_FLOW=1
done
echo "Maestro flows selected (${#FLOWS[@]}):"; printf '  %s\n' "${FLOWS[@]##*/}"
for flow in "${FLOWS[@]}"; do maestro check-syntax "$flow"; done

python3 "$ROOT/scripts/maestro/fixture_server.py" --host 127.0.0.1 --port "$FIXTURE_PORT" \
  >"$ARTIFACT_ROOT/fixture.log" 2>&1 &
FIXTURE_PID=$!
trap 'kill "$FIXTURE_PID" 2>/dev/null || true' EXIT
curl --fail --retry 30 --retry-connrefused --retry-delay 1 \
  "http://127.0.0.1:${FIXTURE_PORT}/__fixture/status" >/dev/null
curl --fail -X POST "http://127.0.0.1:${FIXTURE_PORT}/__fixture/reset" >/dev/null

APK_PATH="$ROOT/app-android/app/build/outputs/apk/debug/app-debug.apk"
if [[ "${MAESTRO_SKIP_BUILD:-0}" != "1" ]]; then
  pushd "$ROOT/app-android" >/dev/null
  ./gradlew lintDebug assembleDebug -PbookclubApiBaseUrl="$ANDROID_API_URL" \
    2>&1 | tee "$ARTIFACT_ROOT/gradle.log"
  popd >/dev/null
  [[ -f "$APK_PATH" ]] || { echo "Debug APK not found at $APK_PATH" >&2; exit 1; }
  adb -s "$ANDROID_DEVICE_ID" install -r "$APK_PATH"
fi
adb -s "$ANDROID_DEVICE_ID" shell pm clear "$APP_ID" >/dev/null
# Android 17+ gates the emulator host alias (10.0.2.2) behind ACCESS_LOCAL_NETWORK, declared in the
# debug manifest only. Older images do not know the permission; the failure is harmless.
adb -s "$ANDROID_DEVICE_ID" shell pm grant "$APP_ID" android.permission.ACCESS_LOCAL_NETWORK 2>/dev/null || true

maestro --udid "$ANDROID_DEVICE_ID" test "${FLOWS[@]}" \
  -e APP_ID="$APP_ID" \
  -e FIXTURE_PORT="$FIXTURE_PORT" \
  --format JUNIT \
  --output "$ARTIFACT_ROOT/junit.xml" \
  --test-output-dir "$ARTIFACT_ROOT/tests" \
  --debug-output "$ARTIFACT_ROOT/debug"

if [[ "$ACCOUNT_EXPORT_FLOW" == "1" ]]; then
  curl --fail "http://127.0.0.1:${FIXTURE_PORT}/__fixture/account-export-attempts" \
    | python3 "$ROOT/scripts/maestro/assert-account-export-fixture.py"
fi
