#!/usr/bin/env bash

set -euo pipefail

SPIKE_DIRECTORY="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
REPOSITORY_ROOT="$(cd -- "${SPIKE_DIRECTORY}/../.." && pwd)"
TARGET_DIRECTORY="${SPIKE_DIRECTORY}/Sources/BookclubOpenAPISpike"
CONTRACT_FILE="${REPOSITORY_ROOT}/contracts/bookclub-api-v1.openapi.json"
INPUT_FILE="${TARGET_DIRECTORY}/openapi.json"
GENERATED_DIRECTORY="${TARGET_DIRECTORY}/GeneratedSources"
MEASURE_DIRECTORY="${SPIKE_DIRECTORY}/.spike-measurements"

if [[ ! -f "${CONTRACT_FILE}" ]]; then
  echo "Missing ${CONTRACT_FILE}" >&2
  exit 1
fi

cleanup() {
  rm -f -- "${INPUT_FILE}"
  rm -rf -- "${GENERATED_DIRECTORY}" "${MEASURE_DIRECTORY}"
}
trap cleanup EXIT

mkdir -p "${MEASURE_DIRECTORY}"
cp "${CONTRACT_FILE}" "${INPUT_FILE}"

echo "Resolving pinned Swift OpenAPI dependencies..."
swift package resolve

echo "Generating Swift types and client..."
/usr/bin/time -p \
  swift package plugin \
    --allow-writing-to-package-directory \
    generate-code-from-openapi \
    --target BookclubOpenAPISpike \
  2> >(tee "${MEASURE_DIRECTORY}/generation-time.txt" >&2)

if [[ ! -d "${GENERATED_DIRECTORY}" ]]; then
  echo "Generator did not produce ${GENERATED_DIRECTORY}" >&2
  exit 1
fi

du -sh "${GENERATED_DIRECTORY}"
find "${GENERATED_DIRECTORY}" -type f -name '*.swift' -print | sort
rg -n \
  'createClubInvitation|listClubInvitations|acceptClubInvitation|revokeClubInvitation|closeClub|reopenClub|previewClubOwnershipTransfer|transferClubOwnership|leaveClub|archiveClubBook|unarchiveClubBook|deleteClubBook|withdrawClubReading' \
  "${GENERATED_DIRECTORY}" || true

echo "Building the package cleanly..."
first_output="${MEASURE_DIRECTORY}/first-generated"
cp -R "${GENERATED_DIRECTORY}" "${first_output}"
rm -rf -- "${GENERATED_DIRECTORY}"
rm -rf -- .build
build_status=0
if /usr/bin/time -p swift build 2> >(tee "${MEASURE_DIRECTORY}/build-time.txt" >&2); then
  build_status=0
else
  build_status=$?
  echo "Clean package build failed with exit status ${build_status}." >&2
fi

echo "Regenerating to verify deterministic output..."
swift package plugin \
  --allow-writing-to-package-directory \
  generate-code-from-openapi \
  --target BookclubOpenAPISpike
diff -ru "${first_output}" "${GENERATED_DIRECTORY}"

echo "Generation and clean-build measurements:"
cat "${MEASURE_DIRECTORY}/generation-time.txt"
cat "${MEASURE_DIRECTORY}/build-time.txt"

exit "${build_status}"
