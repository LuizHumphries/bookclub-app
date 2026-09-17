#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
REPOSITORY_ROOT="$(cd -- "${SCRIPT_DIR}/../.." && pwd)"
CHECK_SCRIPT="${SCRIPT_DIR}/check-bookclub-api.sh"
BASE_CONTRACT="${REPOSITORY_ROOT}/contracts/bookclub-api-v1.openapi.json"

if ! command -v jq >/dev/null 2>&1; then
  echo "Contract regression probes require jq." >&2
  exit 1
fi

temporary_directory="$(mktemp -d "${TMPDIR:-/tmp}/bookclub-contract-probes.XXXXXX")"
trap 'rm -rf -- "${temporary_directory}"' EXIT

corrupted_contract="${temporary_directory}/corrupted.json"
printf '%s\n' '{"openapi":' >"${corrupted_contract}"
if "${CHECK_SCRIPT}" "${corrupted_contract}" >/dev/null 2>&1; then
  echo "Corrupted contract unexpectedly passed." >&2
  exit 1
fi
echo "negative probe passed: corrupted-json"

expect_failure() {
  local name="$1"
  local filter="$2"
  local mutated="${temporary_directory}/${name}.json"

  jq "${filter}" "${BASE_CONTRACT}" >"${mutated}"
  if "${CHECK_SCRIPT}" "${mutated}" >/dev/null 2>&1; then
    echo "Negative contract probe unexpectedly passed: ${name}" >&2
    exit 1
  fi
  echo "negative probe passed: ${name}"
}

expect_failure "operation-binding" \
  '.paths["/v1/clubs/{clubId}/close"].post.operationId = "wrongOperation"'

expect_failure "past-read-operation-binding" \
  '.paths["/v1/clubs/{clubId}/past-reads"].post.operationId = "wrongOperation"'

expect_failure "finish-operation-binding" \
  '.paths["/v1/clubs/{clubId}/club-books/{clubBookId}/finish"].post.operationId = "wrongOperation"'

expect_failure "grace-operation-binding" \
  '.paths["/v1/clubs/{clubId}/club-books/{clubBookId}/grace"].post.operationId = "wrongOperation"'

expect_failure "club-book-terminal-state" \
  '.paths["/v1/clubs/{clubId}/past-reads"].post.responses["201"].content["application/json"].schema.properties.state.enum = ["available", "archived"]'

expect_failure "club-available-actions" \
  '.paths["/v1/clubs/{clubId}"].get.responses["200"].content["application/json"].schema.properties.availableActions.items.enum = ["edit_club"]'

expect_failure "club-list-available-actions" \
  '.paths["/v1/clubs"].get.responses["200"].content["application/json"].schema.items.properties.availableActions.items.enum = ["edit_club"]'

expect_failure "club-update-available-actions" \
  '.paths["/v1/clubs/{clubId}"].patch.responses["200"].content["application/json"].schema.properties.availableActions.items.enum = ["edit_club"]'

expect_failure "club-close-available-actions" \
  '.paths["/v1/clubs/{clubId}/close"].post.responses["200"].content["application/json"].schema.properties.availableActions.items.enum = ["edit_club"]'

expect_failure "club-reopen-available-actions" \
  '.paths["/v1/clubs/{clubId}/reopen"].post.responses["200"].content["application/json"].schema.properties.availableActions.items.enum = ["edit_club"]'

expect_failure "club-accept-200-available-actions" \
  '.paths["/v1/club-invitations/{token}/accept"].post.responses["200"].content["application/json"].schema.properties.availableActions.items.enum = ["edit_club"]'

expect_failure "club-accept-201-available-actions" \
  '.paths["/v1/club-invitations/{token}/accept"].post.responses["201"].content["application/json"].schema.properties.availableActions.items.enum = ["edit_club"]'

expect_failure "club-transfer-available-actions" \
  '.paths["/v1/clubs/{clubId}/ownership-transfer"].post.responses["200"].content["application/json"].schema.properties.club.properties.availableActions.items.enum = ["edit_club"]'

expect_failure "membership-available-actions" \
  '.paths["/v1/clubs/{clubId}/memberships"].get.responses["200"].content["application/json"].schema.properties.memberships.items.properties.availableActions.items.enum = ["block"]'

expect_failure "membership-promote-available-actions" \
  '.paths["/v1/clubs/{clubId}/memberships/{membershipId}/promote"].post.responses["200"].content["application/json"].schema.properties.availableActions.items.enum = ["block"]'

expect_failure "membership-demote-available-actions" \
  '.paths["/v1/clubs/{clubId}/memberships/{membershipId}/demote"].post.responses["200"].content["application/json"].schema.properties.availableActions.items.enum = ["block"]'

expect_failure "membership-block-available-actions" \
  '.paths["/v1/clubs/{clubId}/memberships/{membershipId}/block"].post.responses["200"].content["application/json"].schema.properties.availableActions.items.enum = ["block"]'

expect_failure "membership-unblock-available-actions" \
  '.paths["/v1/clubs/{clubId}/memberships/{membershipId}/unblock"].post.responses["200"].content["application/json"].schema.properties.availableActions.items.enum = ["block"]'

expect_failure "membership-transfer-previous-available-actions" \
  '.paths["/v1/clubs/{clubId}/ownership-transfer"].post.responses["200"].content["application/json"].schema.properties.previousOwnerMembership.properties.availableActions.items.enum = ["block"]'

expect_failure "membership-transfer-new-available-actions" \
  '.paths["/v1/clubs/{clubId}/ownership-transfer"].post.responses["200"].content["application/json"].schema.properties.newOwnerMembership.properties.availableActions.items.enum = ["block"]'

expect_failure "invitation-status" \
  '.paths["/v1/clubs/{clubId}/invitations"].get.responses["200"].content["application/json"].schema.properties.invitations.items.properties.status.enum = ["open"]'

expect_failure "invitation-issue-200-status" \
  '.paths["/v1/clubs/{clubId}/invitations"].post.responses["200"].content["application/json"].schema.properties.invitation.properties.status.enum = ["open"]'

expect_failure "invitation-issue-201-status" \
  '.paths["/v1/clubs/{clubId}/invitations"].post.responses["201"].content["application/json"].schema.properties.invitation.properties.status.enum = ["open"]'

expect_failure "invitation-revoke-status" \
  '.paths["/v1/clubs/{clubId}/invitations/{invitationId}/revoke"].post.responses["200"].content["application/json"].schema.properties.status.enum = ["open"]'

expect_failure "invitation-share-url" \
  '.paths["/v1/clubs/{clubId}/invitations"].post.responses["200"].content["application/json"].schema.required |= map(select(. != "shareUrl"))'

expect_failure "invitation-accept-projection" \
  '.paths["/v1/club-invitations/{token}/accept"].post.responses["201"].content["application/json"].schema.required |= map(select(. != "availableActions"))'

echo "Bookclub API negative contract probes passed."
