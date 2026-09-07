#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
REPOSITORY_ROOT="$(cd -- "${SCRIPT_DIR}/../.." && pwd)"
SYNC_SCRIPT="${SCRIPT_DIR}/sync-bookclub-api.sh"
BACKEND_CHECKOUT="${REPOSITORY_ROOT}/../bookclub-api"
CONTRACT_DIRECTORY="${REPOSITORY_ROOT}/contracts"
CURRENT_POINTER="${CONTRACT_DIRECTORY}/current"
SNAPSHOT_DIRECTORY="${CONTRACT_DIRECTORY}/snapshots"
LOCK_FILE="${CONTRACT_DIRECTORY}/.sync.lock"
SOURCE_PATH="openapi/v1/openapi.json"
SOURCE_REVISION="953b94682290f0eb510c8f1a1d64cb5bafc79ae0"

checksum_file() {
  shasum -a 256 "$1" | awk '{print $1}'
}

assert_publication() {
  local expected_revision="$1"
  local expected_checksum="$2"
  local expected_pointer="snapshots/${expected_revision}"
  local actual_pointer
  local actual_checksum
  local snapshot_checksum

  actual_pointer="$(readlink "${CURRENT_POINTER}")"
  actual_checksum="$(checksum_file "${CONTRACT_DIRECTORY}/bookclub-api-v1.openapi.json")"
  snapshot_checksum="$(checksum_file "${SNAPSHOT_DIRECTORY}/${expected_revision}/bookclub-api-v1.openapi.json")"
  if [[ "${actual_pointer}" != "${expected_pointer}" ||
        "${actual_checksum}" != "${expected_checksum}" ||
        "${snapshot_checksum}" != "${expected_checksum}" ]]; then
    echo "Publication does not match revision ${expected_revision}." >&2
    echo "pointer=${actual_pointer} current=${actual_checksum} snapshot=${snapshot_checksum}" >&2
    exit 1
  fi
}

if [[ ! -d "${BACKEND_CHECKOUT}" ]]; then
  echo "Backend checkout is required for the local sync E2E: ${BACKEND_CHECKOUT}" >&2
  exit 1
fi
if [[ -e "${LOCK_FILE}" ]]; then
  echo "A synchronization lock already exists; refusing to adopt test state." >&2
  exit 1
fi

before_pointer="$(readlink "${CURRENT_POINTER}")"
before_checksum="$(checksum_file "${CONTRACT_DIRECTORY}/bookclub-api-v1.openapi.json")"
if [[ "${before_pointer}" != "snapshots/${SOURCE_REVISION}" ]]; then
  echo "The sync E2E expects the committed baseline pointer ${SOURCE_REVISION}." >&2
  exit 1
fi

# Pick a real backend revision whose committed OpenAPI bytes differ from the
# baseline. This proves that the pointer swap publishes a new snapshot rather
# than only exercising a same-revision no-op.
alternate_revision=""
alternate_checksum=""
while IFS= read -r candidate_revision; do
  candidate_checksum="$(git -C "${BACKEND_CHECKOUT}" show "${candidate_revision}:${SOURCE_PATH}" 2>/dev/null | checksum_file /dev/stdin)"
  if [[ -n "${candidate_checksum}" && "${candidate_checksum}" != "${before_checksum}" ]]; then
    alternate_revision="${candidate_revision}"
    alternate_checksum="${candidate_checksum}"
    break
  fi
done < <(git -C "${BACKEND_CHECKOUT}" log --format='%H' --all -- "${SOURCE_PATH}")

if [[ -z "${alternate_revision}" || "${alternate_revision}" == "${SOURCE_REVISION}" ||
      "${alternate_checksum}" == "${before_checksum}" ]]; then
  echo "Could not find a second OpenAPI revision with a different checksum." >&2
  exit 1
fi

alternate_snapshot="${SNAPSHOT_DIRECTORY}/${alternate_revision}"
alternate_snapshot_existed=0
if [[ -e "${alternate_snapshot}" ]]; then
  alternate_snapshot_existed=1
fi

cleanup() {
  local status=$?
  trap - EXIT HUP INT TERM

  # Restore the committed baseline if a failure interrupted a successful
  # alternate publication. The explicit revision keeps cleanup offline and
  # deterministic.
  if [[ -L "${CURRENT_POINTER}" ]] &&
     [[ "$(readlink "${CURRENT_POINTER}" 2>/dev/null || true)" != "${before_pointer}" ]]; then
    BOOKCLUB_CONTRACT_SYNC_FORCE=1 "${SYNC_SCRIPT}" \
      --backend-checkout "${BACKEND_CHECKOUT}" \
      --source-revision "${SOURCE_REVISION}" >/dev/null 2>&1 || status=1
  fi

  if [[ -e "${LOCK_FILE}" ]]; then
    rm -f -- "${LOCK_FILE}"
  fi
  if (( ! alternate_snapshot_existed )) && [[ -d "${alternate_snapshot}" ]]; then
    rm -rf -- "${alternate_snapshot}"
  fi
  exit "${status}"
}
trap cleanup EXIT HUP INT TERM

# Same-revision refresh remains a no-op and leaves both public links unchanged.
if ! "${SYNC_SCRIPT}" \
    --backend-checkout "${BACKEND_CHECKOUT}" \
    --source-revision "${SOURCE_REVISION}" >/dev/null 2>&1; then
  echo "No-op contract synchronization unexpectedly failed." >&2
  exit 1
fi
assert_publication "${SOURCE_REVISION}" "${before_checksum}"

# A genuinely different revision must publish a new snapshot and checksum.
if ! BOOKCLUB_CONTRACT_SYNC_FORCE=1 "${SYNC_SCRIPT}" \
    --backend-checkout "${BACKEND_CHECKOUT}" \
    --source-revision "${alternate_revision}" >/dev/null 2>&1; then
  echo "Two-revision contract synchronization unexpectedly failed." >&2
  exit 1
fi
assert_publication "${alternate_revision}" "${alternate_checksum}"
if [[ "${alternate_checksum}" == "${before_checksum}" ]]; then
  echo "The two sync revisions unexpectedly have the same checksum." >&2
  exit 1
fi

# Return to the baseline before proving that a staged failure cannot move the
# public pointer or overwrite its checksum.
BOOKCLUB_CONTRACT_SYNC_FORCE=1 "${SYNC_SCRIPT}" \
  --backend-checkout "${BACKEND_CHECKOUT}" \
  --source-revision "${SOURCE_REVISION}" >/dev/null 2>&1
assert_publication "${SOURCE_REVISION}" "${before_checksum}"

if BOOKCLUB_CONTRACT_SYNC_FORCE=1 BOOKCLUB_CONTRACT_SYNC_FAIL_AFTER_STAGE=1 \
    "${SYNC_SCRIPT}" --backend-checkout "${BACKEND_CHECKOUT}" \
    --source-revision "${alternate_revision}" >/dev/null 2>&1; then
  echo "Injected sync failure unexpectedly succeeded." >&2
  exit 1
fi
assert_publication "${SOURCE_REVISION}" "${before_checksum}"

# A lock containing a dead PID is recoverable without a race-prone
# check-then-create sequence. The child has exited before the stale lock is
# installed, so kill -0 must report it as dead on macOS and Linux alike.
stale_owner_pid="$(
  (exit 0) &
  stale_child=$!
  wait "${stale_child}"
  printf '%s' "${stale_child}"
)"
printf '%s\n' "${stale_owner_pid}" >"${LOCK_FILE}"

if ! BOOKCLUB_CONTRACT_SYNC_FORCE=1 "${SYNC_SCRIPT}" \
    --backend-checkout "${BACKEND_CHECKOUT}" \
    --source-revision "${alternate_revision}" >/dev/null 2>&1; then
  echo "Stale-lock recovery synchronization unexpectedly failed." >&2
  exit 1
fi
assert_publication "${alternate_revision}" "${alternate_checksum}"
if [[ -e "${LOCK_FILE}" ]]; then
  echo "Stale-lock recovery left the synchronization lock behind." >&2
  exit 1
fi

# Keep the worktree at its committed baseline after the E2E.
BOOKCLUB_CONTRACT_SYNC_FORCE=1 "${SYNC_SCRIPT}" \
  --backend-checkout "${BACKEND_CHECKOUT}" \
  --source-revision "${SOURCE_REVISION}" >/dev/null 2>&1
assert_publication "${SOURCE_REVISION}" "${before_checksum}"

for residue in \
  "${CONTRACT_DIRECTORY}"/.sync-owner-* \
  "${CONTRACT_DIRECTORY}"/.current-* \
  "${CONTRACT_DIRECTORY}"/.rollback-* \
  "${SNAPSHOT_DIRECTORY}"/.staging-*; do
  if [[ -e "${residue}" || -L "${residue}" ]]; then
    echo "Contract synchronization left temporary residue: ${residue}" >&2
    exit 1
  fi
done
if [[ -e "${LOCK_FILE}" ]]; then
  echo "Contract synchronization left the synchronization lock behind." >&2
  exit 1
fi

echo "Atomic contract sync E2E passed: two checksums, publication, failure injection, and stale-lock recovery."
