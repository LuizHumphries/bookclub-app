#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
RUN_ID="${GITHUB_RUN_ID:-local}-${GITHUB_RUN_ATTEMPT:-0}-$$-$(date +%s%N)"
ARTIFACT_ROOT="${MAESTRO_ARTIFACT_DIR:-${ROOT}/artifacts/maestro/android/$(date +%Y%m%d-%H%M%S)-${RUN_ID}}"
FIXTURE_PORT="38765"
ANDROID_API_URL="http://10.0.2.2:${FIXTURE_PORT}"
mkdir -p "$ARTIFACT_ROOT"

export MAESTRO_CLI_NO_ANALYTICS=1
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
[[ "$ANDROID_DEVICE_ID" == emulator-* ]] || { echo "Maestro smoke requires a disposable Android emulator" >&2; exit 1; }
[[ "$(adb -s "$ANDROID_DEVICE_ID" shell getprop ro.kernel.qemu | tr -d '\r')" == "1" ]] || {
  echo "Maestro smoke refuses a physical Android device" >&2
  exit 1
}

python3 "$ROOT/scripts/maestro/fixture_server.py" --host 127.0.0.1 --port "$FIXTURE_PORT" \
  >"$ARTIFACT_ROOT/fixture.log" 2>&1 &
FIXTURE_PID=$!
trap 'kill "$FIXTURE_PID" 2>/dev/null || true' EXIT
curl --fail --retry 30 --retry-connrefused --retry-delay 1 \
  "http://127.0.0.1:${FIXTURE_PORT}/__fixture/status" >/dev/null
curl --fail -X POST "http://127.0.0.1:${FIXTURE_PORT}/__fixture/reset" >/dev/null

pushd "$ROOT/app-android" >/dev/null
./gradlew --no-daemon lintDebug assembleDebug \
  -PbookclubApiBaseUrl="$ANDROID_API_URL" \
  2>&1 | tee "$ARTIFACT_ROOT/gradle.log"
popd >/dev/null

APK_PATH="$ROOT/app-android/app/build/outputs/apk/debug/app-debug.apk"
[[ -f "$APK_PATH" ]] || { echo "Debug APK not found at $APK_PATH" >&2; exit 1; }
adb -s "$ANDROID_DEVICE_ID" install -r "$APK_PATH"
adb -s "$ANDROID_DEVICE_ID" shell pm clear com.bookclub.app.debug >/dev/null

for flow in "$ROOT"/.maestro/*.yaml; do
  [[ "$(basename "$flow")" == "config.yaml" ]] && continue
  maestro check-syntax "$flow"
done

FLOW_TARGET="$ROOT/.maestro"
if [[ -n "${MAESTRO_FLOW:-}" ]]; then
  FLOW_NAME="$MAESTRO_FLOW"
  [[ "$FLOW_NAME" == *.yaml ]] || FLOW_NAME="${FLOW_NAME}.yaml"
  [[ "$FLOW_NAME" != */* ]] || { echo "MAESTRO_FLOW must be a flow filename" >&2; exit 1; }
  FLOW_TARGET="$ROOT/.maestro/$FLOW_NAME"
  [[ -f "$FLOW_TARGET" ]] || { echo "Maestro flow not found: $FLOW_NAME" >&2; exit 1; }
  echo "Maestro flow filter: $FLOW_NAME"
fi

maestro --udid "$ANDROID_DEVICE_ID" test "$FLOW_TARGET" \
  -e APP_ID=com.bookclub.app.debug \
  --include-tags smoke \
  --format JUNIT \
  --output "$ARTIFACT_ROOT/junit.xml" \
  --test-output-dir "$ARTIFACT_ROOT/tests" \
  --debug-output "$ARTIFACT_ROOT/debug"
