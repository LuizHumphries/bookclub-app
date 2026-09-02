#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
REPOSITORY_ROOT="$(cd -- "${SCRIPT_DIR}/../.." && pwd)"
CONTRACT_DIRECTORY="${REPOSITORY_ROOT}/contracts"
CONTRACT_FILE="${CONTRACT_DIRECTORY}/bookclub-api-v1.openapi.json"
README_FILE="${CONTRACT_DIRECTORY}/README.md"
SNAPSHOT_DIRECTORY="${CONTRACT_DIRECTORY}/snapshots"
CURRENT_POINTER="${CONTRACT_DIRECTORY}/current"
SOURCE_PATH="openapi/v1/openapi.json"
DEFAULT_BACKEND_REPOSITORY="LuizHumphries/bookclub-api"

source_revision=""
backend_checkout=""
github_repository=""
backend_repository="${DEFAULT_BACKEND_REPOSITORY}"
source_ref=""
deployment_id=""
deployment_environment=""
deployment_state=""

usage() {
  cat <<'EOF'
Usage:
  sync-bookclub-api.sh --source-revision SHA --backend-checkout PATH [metadata options]
  sync-bookclub-api.sh --source-revision SHA --github-repository OWNER/REPO [metadata options]

Required source options:
  --source-revision SHA       Full 40-character commit SHA (never a moving ref).
  --backend-checkout PATH     Local backend checkout to read.
  --github-repository OWNER/REPO
                              GitHub repository; uses BOOKCLUB_API_READ_TOKEN.

Optional provenance options:
  --backend-repository OWNER/REPO
  --source-ref REF           Informational label only; the full SHA remains authoritative.
  --deployment-id ID
  --deployment-environment NAME
  --deployment-state STATE
EOF
}

fail() {
  echo "Contract synchronization failed: $*" >&2
  exit 1
}

require_value() {
  if [[ $# -lt 2 || -z "${2}" ]]; then
    fail "${1} requires a value"
  fi
}

validate_safe_metadata() {
  local name="$1"
  local value="$2"
  if [[ "${value}" == *$'\n'* || "${value}" == *$'\r'* ]]; then
    fail "${name} cannot contain a newline"
  fi
}

while (($# > 0)); do
  case "$1" in
    --source-revision)
      require_value "$@"
      source_revision="$2"
      shift 2
      ;;
    --backend-checkout)
      require_value "$@"
      backend_checkout="$2"
      shift 2
      ;;
    --github-repository)
      require_value "$@"
      github_repository="$2"
      shift 2
      ;;
    --backend-repository)
      require_value "$@"
      backend_repository="$2"
      shift 2
      ;;
    --source-ref)
      require_value "$@"
      source_ref="$2"
      shift 2
      ;;
    --deployment-id)
      require_value "$@"
      deployment_id="$2"
      shift 2
      ;;
    --deployment-environment)
      require_value "$@"
      deployment_environment="$2"
      shift 2
      ;;
    --deployment-state)
      require_value "$@"
      deployment_state="$2"
      shift 2
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      fail "unknown option: $1"
      ;;
  esac
done

if [[ ! "${source_revision}" =~ ^[0-9a-fA-F]{40}$ ]]; then
  fail "--source-revision must be a full 40-character commit SHA"
fi
source_revision="$(printf '%s' "${source_revision}" | tr '[:upper:]' '[:lower:]')"

if [[ -n "${backend_checkout}" && -n "${github_repository}" ]] ||
   [[ -z "${backend_checkout}" && -z "${github_repository}" ]]; then
  fail "provide exactly one of --backend-checkout or --github-repository"
fi

if [[ ! "${backend_repository}" =~ ^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$ ]]; then
  fail "--backend-repository must be OWNER/REPOSITORY"
fi

if [[ -n "${github_repository}" &&
      ! "${github_repository}" =~ ^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$ ]]; then
  fail "--github-repository must be OWNER/REPOSITORY"
fi

for metadata in source_ref deployment_id deployment_environment deployment_state; do
  validate_safe_metadata "${metadata}" "${!metadata}"
done

if ! command -v git >/dev/null 2>&1; then
  fail "git is required"
fi
if ! command -v jq >/dev/null 2>&1; then
  fail "jq is required"
fi

checksum_file() {
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$1" | awk '{print $1}'
  elif command -v shasum >/dev/null 2>&1; then
    shasum -a 256 "$1" | awk '{print $1}'
  else
    fail "sha256sum or shasum is required"
  fi
}

temporary_directory="$(mktemp -d "${TMPDIR:-/tmp}/bookclub-contract-sync.XXXXXX")"
trap 'rm -rf -- "${temporary_directory}"' EXIT
source_file="${temporary_directory}/openapi.json"

if [[ -n "${backend_checkout}" ]]; then
  if ! backend_checkout="$(cd -- "${backend_checkout}" && pwd)"; then
    fail "backend checkout does not exist"
  fi

  if ! actual_revision="$(git -C "${backend_checkout}" rev-parse "${source_revision}^{commit}" 2>/dev/null)"; then
    fail "backend checkout cannot resolve the requested source revision"
  fi
  if [[ "${actual_revision}" != "${source_revision}" ]]; then
    fail "backend checkout resolved a different source revision"
  fi

  if [[ -n "$(git -C "${backend_checkout}" status --porcelain --untracked-files=all)" ]]; then
    fail "backend checkout is dirty; refusing a non-publishable source"
  fi

  if ! git -C "${backend_checkout}" cat-file -e "${source_revision}:${SOURCE_PATH}" 2>/dev/null; then
    fail "requested source revision does not contain ${SOURCE_PATH}"
  fi
  if ! git -C "${backend_checkout}" show "${source_revision}:${SOURCE_PATH}" >"${source_file}" 2>/dev/null; then
    fail "could not read the committed OpenAPI artifact"
  fi

  if [[ -z "${source_ref}" ]]; then
    source_ref="deployed revision (full SHA; no moving ref)"
  fi
  refresh_command="./scripts/contracts/sync-bookclub-api.sh --backend-checkout ../bookclub-api --source-revision ${source_revision}"
else
  if [[ -z "${BOOKCLUB_API_READ_TOKEN:-}" ]]; then
    fail "GitHub synchronization requires BOOKCLUB_API_READ_TOKEN in the environment"
  fi

  remote_repository="https://github.com/${github_repository}.git"
  github_checkout="${temporary_directory}/backend"
  mkdir -p "${github_checkout}"
  if ! git -C "${github_checkout}" init -q; then
    fail "could not initialize the temporary GitHub checkout"
  fi
  if ! git -C "${github_checkout}" remote add origin "${remote_repository}"; then
    fail "could not configure the temporary GitHub checkout"
  fi
  if ! GIT_ASKPASS="${SCRIPT_DIR}/git-askpass.sh" GIT_TERMINAL_PROMPT=0 \
      git -C "${github_checkout}" -c credential.helper= \
      fetch --depth=1 origin "${source_revision}" >/dev/null 2>&1; then
    fail "GitHub could not fetch the requested source revision"
  fi
  if ! actual_revision="$(git -C "${github_checkout}" rev-parse "${source_revision}^{commit}" 2>/dev/null)"; then
    fail "GitHub checkout cannot resolve the requested source revision"
  fi
  if [[ "${actual_revision}" != "${source_revision}" ]]; then
    fail "GitHub checkout resolved a different source revision"
  fi
  if ! git -C "${github_checkout}" show "${source_revision}:${SOURCE_PATH}" >"${source_file}" 2>/dev/null; then
    fail "requested source revision does not contain ${SOURCE_PATH}"
  fi
  source_ref="${source_ref:-deployed revision (full SHA; no moving ref)}"
  refresh_command="./scripts/contracts/sync-bookclub-api.sh --github-repository ${github_repository} --source-revision ${source_revision}"
fi

if ! jq -e 'type == "object"' "${source_file}" >/dev/null; then
  fail "the source artifact is not valid JSON"
fi

source_checksum="$(checksum_file "${source_file}")"
sync_time="$(date -u '+%Y-%m-%dT%H:%M:%SZ')"

mkdir -p "${CONTRACT_DIRECTORY}" "${SNAPSHOT_DIRECTORY}"

# Refreshes serialize behind a scoped lock. A hard link publishes a fully
# written PID atomically, so a contender never observes a newly-created lock
# before its owner metadata exists. A dead owner's file is claimed by rename
# before removal, which makes stale-lock recovery race-safe.
lock_file="${CONTRACT_DIRECTORY}/.sync.lock"
lock_acquired=0
lock_owner_candidate="${CONTRACT_DIRECTORY}/.sync-owner-$$"
printf '%s\n' "$$" >"${lock_owner_candidate}"
for attempt in $(seq 1 120); do
  if ln "${lock_owner_candidate}" "${lock_file}" 2>/dev/null; then
    lock_acquired=1
    rm -f -- "${lock_owner_candidate}"
    break
  fi

  owner_pid=""
  if [[ -f "${lock_file}" ]]; then
    owner_pid="$(sed -n '1p' "${lock_file}" 2>/dev/null || true)"
  fi
  if [[ "${owner_pid}" =~ ^[1-9][0-9]*$ ]] && kill -0 "${owner_pid}" 2>/dev/null; then
    sleep 0.05
    continue
  fi

  stale_lock="${lock_file}.stale-$$-${attempt}"
  if mv -- "${lock_file}" "${stale_lock}" 2>/dev/null; then
    rm -rf -- "${stale_lock}"
    if [[ "${owner_pid}" =~ ^[1-9][0-9]*$ ]]; then
      rm -f -- "${CONTRACT_DIRECTORY}/.sync-owner-${owner_pid}"
    fi
  fi
done
if (( ! lock_acquired )); then
  rm -f -- "${lock_owner_candidate}"
  fail "another contract synchronization is already in progress"
fi

staging_directory=""
pointer_temporary=""
pointer_rollback_temporary=""
cleanup_sync() {
  local status=$?
  trap - EXIT HUP INT TERM
  if [[ -n "${pointer_temporary}" && -L "${pointer_temporary}" ]]; then
    rm -f -- "${pointer_temporary}"
  fi
  if [[ -n "${pointer_rollback_temporary}" && -L "${pointer_rollback_temporary}" ]]; then
    rm -f -- "${pointer_rollback_temporary}"
  fi
  if [[ -n "${staging_directory}" && -d "${staging_directory}" ]]; then
    rm -rf -- "${staging_directory}"
  fi
  if (( lock_acquired )); then
    rm -f -- "${lock_file}"
  fi
  if [[ -n "${lock_owner_candidate}" ]]; then
    rm -f -- "${lock_owner_candidate}"
  fi
  rm -rf -- "${temporary_directory}"
  exit "${status}"
}
trap cleanup_sync EXIT HUP INT TERM

if [[ ! -L "${CURRENT_POINTER}" || ! -L "${CONTRACT_FILE}" || ! -L "${README_FILE}" ]]; then
  fail "contract public paths must use the versioned current pointer"
fi

previous_pointer_target="$(readlink "${CURRENT_POINTER}" 2>/dev/null || true)"
if [[ -z "${previous_pointer_target}" ]]; then
  fail "the current pointer must resolve to a versioned snapshot"
fi

# A refresh of the same revision is a no-op. This keeps a scheduled check from
# creating a metadata-only diff while preserving the original synchronization
# time and any deployment evidence recorded in the README.
if [[ "${BOOKCLUB_CONTRACT_SYNC_FORCE:-0}" != "1" && -f "${CONTRACT_FILE}" && -f "${README_FILE}" ]]; then
  current_checksum="$(checksum_file "${CONTRACT_FILE}")"
  current_revision="$(sed -nE 's/^- Source revision: `([0-9a-f]{40})`$/\1/p' "${README_FILE}" | head -n 1)"
  if [[ "${current_checksum}" == "${source_checksum}" && "${current_revision}" == "${source_revision}" ]]; then
    echo "Contract snapshot is already synchronized at the requested revision."
    exit 0
  fi
fi

new_contract="${temporary_directory}/bookclub-api-v1.openapi.json"
new_readme="${temporary_directory}/README.md"
cp "${source_file}" "${new_contract}"

deployment_line="Not supplied by this synchronization run"
if [[ -n "${deployment_id}" || -n "${deployment_environment}" || -n "${deployment_state}" ]]; then
  deployment_line="${deployment_id:-unknown}, environment ${deployment_environment:-unknown}, state ${deployment_state:-unknown}"
fi

cat >"${new_readme}" <<EOF
# Bookclub API contract

bookclub-api-v1.openapi.json is the byte-for-byte OpenAPI snapshot consumed by
the native clients. It is refreshed only from an explicitly named backend
revision.

## Provenance

- Backend repository: ${backend_repository}
- Source revision: ${source_revision}
- Source ref at synchronization (informational only): ${source_ref}
- Source path: ${SOURCE_PATH}
- Deployment: ${deployment_line}
- Synchronized at (UTC): ${sync_time}
- Snapshot SHA-256: ${source_checksum}

The refresh command for this snapshot is:

\`\`\`sh
${refresh_command}
\`\`\`

The backend "main" branch may differ from the deployed revision. This snapshot
follows the explicit source revision above and must not be replaced by an older
moving branch. The synchronization script never uses the protected runtime
documentation endpoint and never prints or stores bearer tokens, documentation
passwords, invitation tokens, or authentication link tokens.

Run ./scripts/contracts/check-bookclub-api.sh after refreshing to validate
the committed transport contract without network access.
EOF

staging_directory="${SNAPSHOT_DIRECTORY}/.staging-${source_revision}-$$"
mkdir "${staging_directory}"
cp "${new_contract}" "${staging_directory}/bookclub-api-v1.openapi.json"
cp "${new_readme}" "${staging_directory}/README.md"

snapshot_directory="${SNAPSHOT_DIRECTORY}/${source_revision}"
if [[ -e "${snapshot_directory}" ]]; then
  if [[ ! -f "${snapshot_directory}/bookclub-api-v1.openapi.json" ||
        "$(checksum_file "${snapshot_directory}/bookclub-api-v1.openapi.json")" != "${source_checksum}" ]]; then
    fail "an existing snapshot has a different checksum"
  fi
  rm -rf -- "${staging_directory}"
  staging_directory=""
else
  if ! mv -- "${staging_directory}" "${snapshot_directory}"; then
    fail "could not publish the versioned snapshot"
  fi
  staging_directory=""
fi

if [[ "${BOOKCLUB_CONTRACT_SYNC_FAIL_AFTER_STAGE:-0}" == "1" ]]; then
  fail "injected failure after staging; current pointer was not changed"
fi

pointer_temporary="${CONTRACT_DIRECTORY}/.current-${source_revision}-$$"
ln -s "snapshots/${source_revision}" "${pointer_temporary}"

# Replacing a symlink is deliberately platform-specific. BSD/macOS mv needs
# -h to avoid following the destination; GNU mv needs -T to treat the target
# as a directory entry rather than a directory to move into. Both forms keep
# the rename atomic and never mutate the snapshot behind `current`.
replace_pointer() {
  local source="$1"
  local target="$2"
  if mv --version >/dev/null 2>&1; then
    mv -fT -- "${source}" "${target}"
  else
    mv -fh -- "${source}" "${target}"
  fi
}

if ! replace_pointer "${pointer_temporary}" "${CURRENT_POINTER}"; then
  fail "could not atomically publish the current pointer"
fi
pointer_temporary=""

published_pointer_target="$(readlink "${CURRENT_POINTER}" 2>/dev/null || true)"
if [[ "${published_pointer_target}" != "snapshots/${source_revision}" ]]; then
  pointer_rollback_temporary="${CONTRACT_DIRECTORY}/.rollback-${source_revision}-$$"
  ln -s "${previous_pointer_target}" "${pointer_rollback_temporary}"
  if ! replace_pointer "${pointer_rollback_temporary}" "${CURRENT_POINTER}"; then
    fail "current pointer validation failed and rollback could not be published"
  fi
  pointer_rollback_temporary=""

  restored_pointer_target="$(readlink "${CURRENT_POINTER}" 2>/dev/null || true)"
  if [[ "${restored_pointer_target}" != "${previous_pointer_target}" ]]; then
    fail "current pointer validation failed and rollback was not confirmed"
  fi
  fail "current pointer did not resolve to requested snapshot"
fi

echo "Synchronized the contract snapshot at the requested revision."
