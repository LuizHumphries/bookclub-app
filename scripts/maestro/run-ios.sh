#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
RUN_ID="${GITHUB_RUN_ID:-local}-${GITHUB_RUN_ATTEMPT:-0}-$$-$(date +%s%N)"
ARTIFACT_ROOT="${MAESTRO_ARTIFACT_DIR:-${ROOT}/artifacts/maestro/ios/$(date +%Y%m%d-%H%M%S)-${RUN_ID}}"
DERIVED_DATA="${MAESTRO_DERIVED_DATA:-${RUNNER_TEMP:-/private/tmp}/bookclub-maestro-ios-derived-data}"
FIXTURE_PORT="${FIXTURE_PORT:-38765}"
KEEP_SIMULATOR="${MAESTRO_KEEP_SIMULATOR:-0}"
# IOS_DEVICE_ID: reuse an already booted simulator (never deleted or shut down by this script).
REUSE_SIMULATOR=0; [[ -z "${IOS_DEVICE_ID:-}" ]] || REUSE_SIMULATOR=1
mkdir -p "$ARTIFACT_ROOT" "$DERIVED_DATA"
FIXTURE_PID=""

: "${JAVA_HOME:=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home}"
export JAVA_HOME
export MAESTRO_CLI_NO_ANALYTICS=1

command -v maestro >/dev/null || { echo "Maestro 2.10.0 is required" >&2; exit 1; }
[[ "$(maestro --version | head -n 1)" == *"2.10.0"* ]] || {
  echo "Expected Maestro 2.10.0" >&2
  maestro --version >&2
  exit 1
}

if [[ "$REUSE_SIMULATOR" == "1" ]]; then
  SIMULATOR_NAME="existing simulator"
  xcrun simctl bootstatus "$IOS_DEVICE_ID" -b
else
  DEVICE_TYPE="$(xcrun simctl list devicetypes | awk -F '[()]' '/iPhone/ {print $2; exit}')"
  RUNTIME="$(xcrun simctl list runtimes | awk -F ' - ' '/^iOS / && $0 !~ /unavailable/ {print $NF; exit}')"
  [[ -n "$DEVICE_TYPE" && -n "$RUNTIME" ]] || { echo "No available iOS Simulator runtime" >&2; exit 1; }
  SIMULATOR_NAME="Bookclub Maestro ${RUN_ID}"
  IOS_DEVICE_ID="$(xcrun simctl create "$SIMULATOR_NAME" "$DEVICE_TYPE" "$RUNTIME")"
  [[ -n "$IOS_DEVICE_ID" ]] || { echo "Could not create disposable iOS Simulator" >&2; exit 1; }
fi
echo "Maestro simulator: ${SIMULATOR_NAME} (${IOS_DEVICE_ID})"
cleanup() {
  [[ -z "$FIXTURE_PID" ]] || kill "$FIXTURE_PID" 2>/dev/null || true
  [[ "$REUSE_SIMULATOR" == "0" ]] || return 0
  if [[ "$KEEP_SIMULATOR" == "1" ]]; then
    echo "Keeping Maestro simulator booted: ${SIMULATOR_NAME} (${IOS_DEVICE_ID})"
  else
    xcrun simctl shutdown "$IOS_DEVICE_ID" 2>/dev/null || true
    xcrun simctl delete "$IOS_DEVICE_ID" 2>/dev/null || true
  fi
}
trap cleanup EXIT
[[ "$REUSE_SIMULATOR" == "1" ]] || { xcrun simctl boot "$IOS_DEVICE_ID"; xcrun simctl bootstatus "$IOS_DEVICE_ID" -b; }

# Flows assert English copy and the English "Open in Bookclub?" dialog. A simulator
# inheriting a pt-BR host locale makes the app render Portuguese (the cause of the
# D2/D3/D5 failures), so pin the simulator to en-US and restart it once if needed.
if ! xcrun simctl spawn "$IOS_DEVICE_ID" defaults read -g AppleLanguages 2>/dev/null | grep -q '"en-US"'; then
  xcrun simctl spawn "$IOS_DEVICE_ID" defaults write -g AppleLanguages -array en-US
  xcrun simctl spawn "$IOS_DEVICE_ID" defaults write -g AppleLocale -string en_US
  xcrun simctl shutdown "$IOS_DEVICE_ID"
  xcrun simctl boot "$IOS_DEVICE_ID"
  xcrun simctl bootstatus "$IOS_DEVICE_ID" -b
fi

SELECT_ARGS=()
[[ -z "${MAESTRO_FLOW:-}" ]] || SELECT_ARGS+=(--flow "$MAESTRO_FLOW")
[[ -z "${MAESTRO_SUITE:-}" ]] || SELECT_ARGS+=(--suite "$MAESTRO_SUITE")
[[ -z "${MAESTRO_SINCE:-}" ]] || SELECT_ARGS+=(--since "$MAESTRO_SINCE")
SELECTED_OUT="$("$ROOT/scripts/maestro/select-flows.sh" ios ${SELECT_ARGS[@]+"${SELECT_ARGS[@]}"})" \
  || { echo "Maestro flow selection failed" >&2; exit 2; }
FLOWS=()
while IFS= read -r flow; do [[ -z "$flow" ]] || FLOWS+=("$flow"); done <<<"$SELECTED_OUT"
if [[ ${#FLOWS[@]} -eq 0 ]]; then echo "No Maestro flows selected for ios" >&2; exit 2; fi
ACCOUNT_EXPORT_FLOW=0
for flow in "${FLOWS[@]}"; do
  [[ "${flow##*/}" != "account.data-export.yaml" ]] || ACCOUNT_EXPORT_FLOW=1
done
echo "Maestro flows selected (${#FLOWS[@]}):"; printf '  %s\n' "${FLOWS[@]##*/}"
for flow in "${FLOWS[@]}"; do maestro check-syntax "$flow"; done

python3 "$ROOT/scripts/maestro/fixture_server.py" --host 127.0.0.1 --port "$FIXTURE_PORT" \
  >"$ARTIFACT_ROOT/fixture.log" 2>&1 &
FIXTURE_PID=$!
curl --fail --retry 30 --retry-connrefused --retry-delay 1 \
  "http://127.0.0.1:${FIXTURE_PORT}/__fixture/status" >/dev/null
curl --fail -X POST "http://127.0.0.1:${FIXTURE_PORT}/__fixture/reset" >/dev/null

if [[ "${MAESTRO_SKIP_BUILD:-0}" != "1" ]]; then
pushd "$ROOT/app-ios" >/dev/null
xcodebuild -project Bookclub.xcodeproj -scheme Bookclub -configuration Debug \
  -sdk iphonesimulator -destination "id=${IOS_DEVICE_ID}" \
  -derivedDataPath "$DERIVED_DATA" CODE_SIGNING_ALLOWED=YES \
  CODE_SIGNING_REQUIRED=NO CODE_SIGN_IDENTITY=- \
  API_BASE_URL="http://127.0.0.1:${FIXTURE_PORT}" \
  APP_LINK_BASE_URL="https://bookclub-api-staging.vercel.app" build \
  2>&1 | tee "$ARTIFACT_ROOT/xcodebuild.log"
popd >/dev/null
fi

APP_PATH="$(find "$DERIVED_DATA/Build/Products" -type d -name 'Bookclub.app' -print -quit)"
[[ -n "$APP_PATH" && -d "$APP_PATH" ]] || { echo "Debug app not found" >&2; exit 1; }
xcrun simctl install "$IOS_DEVICE_ID" "$APP_PATH"

maestro --udid "$IOS_DEVICE_ID" test "${FLOWS[@]}" \
  -e APP_ID=com.bookclub.app.debug \
  -e FIXTURE_PORT="$FIXTURE_PORT" \
  --format JUNIT \
  --output "$ARTIFACT_ROOT/junit.xml" \
  --test-output-dir "$ARTIFACT_ROOT/tests" \
  --debug-output "$ARTIFACT_ROOT/debug"

if [[ "$ACCOUNT_EXPORT_FLOW" == "1" ]]; then
  curl --fail "http://127.0.0.1:${FIXTURE_PORT}/__fixture/account-export-attempts" \
    | python3 "$ROOT/scripts/maestro/assert-account-export-fixture.py"
fi
