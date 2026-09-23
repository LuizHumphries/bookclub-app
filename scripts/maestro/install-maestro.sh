#!/usr/bin/env bash
set -euo pipefail

# Keep the CLI source reviewable and reproducible. Do not switch this to the
# vendor's unversioned bootstrap installer in CI.
MAESTRO_VERSION="2.10.0"
INSTALL_ROOT="${MAESTRO_INSTALL_DIR:-${RUNNER_TEMP:-/private/tmp}/bookclub-maestro-${MAESTRO_VERSION}}"
ARCHIVE="$INSTALL_ROOT/maestro.zip"
URL="https://github.com/mobile-dev-inc/maestro/releases/download/cli-${MAESTRO_VERSION}/maestro.zip"

mkdir -p "$INSTALL_ROOT"
if [[ ! -x "$INSTALL_ROOT/bin/maestro" ]]; then
  curl --fail --location --silent --show-error "$URL" --output "$ARCHIVE"
  rm -rf "$INSTALL_ROOT/unpacked" "$INSTALL_ROOT/bin"
  rm -rf "$INSTALL_ROOT/lib"
  mkdir -p "$INSTALL_ROOT/unpacked"
  unzip -q "$ARCHIVE" -d "$INSTALL_ROOT/unpacked"
  MAESTRO_BINARY="$(find "$INSTALL_ROOT/unpacked" -type f -path '*/bin/maestro' -print -quit)"
  [[ -n "$MAESTRO_BINARY" ]] || MAESTRO_BINARY="$(find "$INSTALL_ROOT/unpacked" -type f -name maestro -perm -111 -print -quit)"
  [[ -n "$MAESTRO_BINARY" ]] || { echo "maestro binary missing from pinned archive" >&2; exit 1; }
  ARCHIVE_HOME="$(dirname "$(dirname "$MAESTRO_BINARY")")"
  cp -R "$ARCHIVE_HOME/." "$INSTALL_ROOT/"
  chmod +x "$INSTALL_ROOT/bin/maestro"
fi

"$INSTALL_ROOT/bin/maestro" --version | grep -F "$MAESTRO_VERSION" >/dev/null || {
  echo "Pinned Maestro version check failed" >&2
  "$INSTALL_ROOT/bin/maestro" --version >&2
  exit 1
}

echo "Pinned Maestro ${MAESTRO_VERSION} installed at ${INSTALL_ROOT}/bin/maestro"
if [[ -n "${GITHUB_PATH:-}" ]]; then
  printf '%s\n' "$INSTALL_ROOT/bin" >> "$GITHUB_PATH"
fi
