#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
REPOSITORY_ROOT="$(cd -- "${SCRIPT_DIR}/../.." && pwd)"
if (($# > 1)); then
  echo "Usage: check-bookclub-api.sh [contract-json]" >&2
  exit 2
fi
CONTRACT_FILE="${1:-${REPOSITORY_ROOT}/contracts/bookclub-api-v1.openapi.json}"

if ! command -v jq >/dev/null 2>&1; then
  echo "Contract check requires jq." >&2
  exit 1
fi

if [[ ! -f "${CONTRACT_FILE}" ]]; then
  echo "Missing contract: ${CONTRACT_FILE}" >&2
  exit 1
fi

# These are the exact operation bindings consumed by the handwritten facade. The
# path and method are part of the assertion: a duplicate operationId elsewhere
# must not make a changed endpoint look valid.
EXPECTED_OPERATIONS='[
  {"id":"getCurrentTermsPolicy","method":"get","path":"/v1/auth/terms","status":"200"},
  {"id":"createClubInvitation","method":"post","path":"/v1/clubs/{clubId}/invitations","status":"201"},
  {"id":"listClubInvitations","method":"get","path":"/v1/clubs/{clubId}/invitations","status":"200"},
  {"id":"acceptClubInvitation","method":"post","path":"/v1/club-invitations/{token}/accept","status":"201"},
  {"id":"revokeClubInvitation","method":"post","path":"/v1/clubs/{clubId}/invitations/{invitationId}/revoke","status":"200"},
  {"id":"closeClub","method":"post","path":"/v1/clubs/{clubId}/close","status":"200"},
  {"id":"reopenClub","method":"post","path":"/v1/clubs/{clubId}/reopen","status":"200"},
  {"id":"previewClubOwnershipTransfer","method":"post","path":"/v1/clubs/{clubId}/ownership-transfer/preview","status":"200"},
  {"id":"transferClubOwnership","method":"post","path":"/v1/clubs/{clubId}/ownership-transfer","status":"200"},
  {"id":"leaveClub","method":"post","path":"/v1/clubs/{clubId}/leave","status":"204"},
  {"id":"archiveClubBook","method":"post","path":"/v1/clubs/{clubId}/club-books/{clubBookId}/archive","status":"200"},
  {"id":"unarchiveClubBook","method":"post","path":"/v1/clubs/{clubId}/club-books/{clubBookId}/unarchive","status":"200"},
  {"id":"deleteClubBook","method":"delete","path":"/v1/clubs/{clubId}/club-books/{clubBookId}","status":"204"},
  {"id":"createPastReadClubBook","method":"post","path":"/v1/clubs/{clubId}/past-reads","status":"201"},
  {"id":"listPastReadReviews","method":"get","path":"/v1/clubs/{clubId}/past-read-reviews","status":"200"},
  {"id":"resolvePastReadReview","method":"post","path":"/v1/clubs/{clubId}/past-read-reviews/{clubBookId}","status":"200"},
  {"id":"confirmImportedReadingRecord","method":"post","path":"/v1/reading-records/{readingRecordId}/confirm-import","status":"200"},
  {"id":"finishClubBook","method":"post","path":"/v1/clubs/{clubId}/club-books/{clubBookId}/finish","status":"200"},
  {"id":"extendClubBookGrace","method":"post","path":"/v1/clubs/{clubId}/club-books/{clubBookId}/grace","status":"200"},
  {"id":"withdrawClubReading","method":"post","path":"/v1/clubs/{clubId}/readings/{readingId}/withdraw","status":"200"},
  {"id":"selectPendingClubReading","method":"post","path":"/v1/clubs/{clubId}/readings/{readingId}/select","status":"200"},
  {"id":"activateClubReading","method":"post","path":"/v1/clubs/{clubId}/readings/{readingId}/activate","status":"200"},
  {"id":"listSharedReadingRounds","method":"get","path":"/v1/clubs/{clubId}/shared-reading-rounds","status":"200"},
  {"id":"createSharedReadingRound","method":"post","path":"/v1/clubs/{clubId}/shared-reading-rounds","status":"201"},
  {"id":"getSharedReadingRound","method":"get","path":"/v1/clubs/{clubId}/shared-reading-rounds/{roundId}","status":"200"},
  {"id":"patchSharedReadingRound","method":"patch","path":"/v1/clubs/{clubId}/shared-reading-rounds/{roundId}","status":"200"},
  {"id":"startSharedReadingRound","method":"post","path":"/v1/clubs/{clubId}/shared-reading-rounds/{roundId}/start","status":"200"},
  {"id":"cancelSharedReadingRound","method":"post","path":"/v1/clubs/{clubId}/shared-reading-rounds/{roundId}/cancel","status":"204"},
  {"id":"extendSharedReadingRound","method":"post","path":"/v1/clubs/{clubId}/shared-reading-rounds/{roundId}/extend","status":"200"},
  {"id":"finalizeSharedReadingRound","method":"post","path":"/v1/clubs/{clubId}/shared-reading-rounds/{roundId}/finalize","status":"200"},
  {"id":"getReadingStats","method":"get","path":"/v1/reading-stats","status":"200"},
  {"id":"getEngagementSettings","method":"get","path":"/v1/engagement-settings","status":"200"},
  {"id":"updateEngagementSettings","method":"patch","path":"/v1/engagement-settings","status":"200"},
  {"id":"setBirthMonth","method":"put","path":"/v1/auth/age","status":"200"},
  {"id":"recordAgeSignal","method":"put","path":"/v1/auth/age-signal","status":"200"},
  {"id":"upsertPushInstallation","method":"put","path":"/v1/push-installations/current","status":"204"},
  {"id":"deletePushInstallation","method":"delete","path":"/v1/push-installations/current","status":"204"},
  {"id":"getClubLeaderboard","method":"get","path":"/v1/clubs/{clubId}/leaderboard","status":"200"},
  {"id":"createSafetyReport","method":"post","path":"/v1/safety/reports","status":"201"},
  {"id":"getSafetyReport","method":"get","path":"/v1/safety/reports/{reportId}","status":"200"},
  {"id":"listModerationReports","method":"get","path":"/v1/moderation/reports","status":"200"},
  {"id":"getModerationReport","method":"get","path":"/v1/moderation/reports/{reportId}","status":"200"},
  {"id":"closeModerationReport","method":"patch","path":"/v1/moderation/reports/{reportId}","status":"200"},
  {"id":"setModerationReportRestriction","method":"put","path":"/v1/moderation/reports/{reportId}/restriction","status":"200"},
  {"id":"setModerationUserSuspension","method":"put","path":"/v1/moderation/users/{userId}/suspension","status":"200"}
]'

EXPECTED_CLUB_ACTIONS='["edit_club", "delete_club", "close_club", "reopen_club"]'
EXPECTED_MEMBERSHIP_ACTIONS='["block", "unblock", "remove", "promote", "demote", "transfer_ownership", "leave_club"]'
EXPECTED_INVITATION_STATUSES='["open", "accepted", "revoked", "capacity_rejected", "creator_blocked", "expired"]'
EXPECTED_CLUB_REQUIRED_FIELDS='["id", "name", "description", "image", "avatarPreset", "state", "readingMode", "sharedReadingDurationDays", "lateJoinPolicy", "allowsReadingImport", "closedAt", "createdAt", "updatedAt", "viewerMembership", "availableActions"]'
EXPECTED_CLUB_FIELDS='["id", "name", "description", "image", "avatarPreset", "state", "readingMode", "sharedReadingDurationDays", "lateJoinPolicy", "allowsReadingImport", "closedAt", "createdAt", "updatedAt", "viewerMembership", "availableActions", "isRestricted"]'
EXPECTED_CLUB_LIST_REQUIRED_FIELDS='["id", "name", "description", "image", "avatarPreset", "state", "readingMode", "sharedReadingDurationDays", "lateJoinPolicy", "allowsReadingImport", "closedAt", "createdAt", "updatedAt", "viewerMembership", "availableActions", "summary"]'
EXPECTED_CLUB_LIST_FIELDS='["id", "name", "description", "image", "avatarPreset", "state", "readingMode", "sharedReadingDurationDays", "lateJoinPolicy", "allowsReadingImport", "closedAt", "createdAt", "updatedAt", "viewerMembership", "availableActions", "isRestricted", "summary"]'

# Do not print the document: contract content can include deploy-specific URLs.
jq -e 'type == "object"' "${CONTRACT_FILE}" >/dev/null
jq -e '(.openapi | type == "string" and test("^3\\.1\\.[0-9]+$"))' "${CONTRACT_FILE}" >/dev/null

jq -e --argjson expected "${EXPECTED_OPERATIONS}" '
  . as $doc
  | def operation($entry): $doc.paths[$entry.path][$entry.method] // {};
  ([ $doc.paths[]? | .[]? | .operationId? | select(type == "string") ] ) as $all
  | if ($all | length) != ($all | unique | length) then error("duplicate operationId") else . end
  | ([ $expected[] as $entry | select((operation($entry).operationId // "") != $entry.id) ]) as $wrong_binding
  | if ($wrong_binding | length) > 0 then error("required operation is not bound to its exact path and method") else . end
  | ([ $expected[] as $entry | select(((operation($entry).responses // {}) | has($entry.status)) | not) ]) as $missing_status
  | if ($missing_status | length) > 0 then error("required operation status is missing") else true end
' "${CONTRACT_FILE}" >/dev/null

jq -e --argjson expected "${EXPECTED_OPERATIONS}" --argjson club "${EXPECTED_CLUB_ACTIONS}" --argjson membership "${EXPECTED_MEMBERSHIP_ACTIONS}" --argjson statuses "${EXPECTED_INVITATION_STATUSES}" --argjson club_fields "${EXPECTED_CLUB_FIELDS}" --argjson club_required "${EXPECTED_CLUB_REQUIRED_FIELDS}" --argjson club_list_fields "${EXPECTED_CLUB_LIST_FIELDS}" --argjson club_list_required "${EXPECTED_CLUB_LIST_REQUIRED_FIELDS}" '
  def inline_refs($root):
    if type == "object" then
      if has("$ref") then
        (.["$ref"] | ltrimstr("#/") | split("/")) as $path
        | ($root | getpath($path)) as $target
        | ($target | inline_refs($root)) + (del(.["$ref"]) | map_values(inline_refs($root)))
      else map_values(inline_refs($root)) end
    elif type == "array" then map(inline_refs($root))
    else . end;
  . as $raw
  | inline_refs($raw)
  | . as $doc
  | def operation($id;$method;$path): $doc.paths[$path][$method] // {};
  def schema($id;$method;$path;$status):
    (operation($id;$method;$path).responses[$status].content["application/json"].schema) // null;
  def exact_array_enum($value;$wanted):
    (($value | type) == "object")
    and ($value.type == "array")
    and (($value.items | type) == "object")
    and ($value.items.type == "string")
    and ($value.items.enum == $wanted);
  def exact_string_enum($value;$wanted):
    (($value | type) == "object")
    and ($value.type == "string")
    and ($value.enum == $wanted);
  def exact_fields($value;$required;$wanted):
    (($value | type) == "object")
    and ($value.type == "object")
    and (($value.required // []) | sort == ($required | sort))
    and ((($value.properties // {}) | keys) | sort == ($wanted | sort));
  def club_projection($value;$where):
    (if $value.type == "array" then $value.items else $value end) as $projection
    | exact_fields(
        $projection;
        if $where == "list" then $club_list_required else $club_required end;
        if $where == "list" then $club_list_fields else $club_fields end
      );
  def club_book_terminal($value):
    exact_fields(
      $value;
      ["id", "clubId", "state", "registeredAt", "archivedAt", "pastReadAt", "readOn", "readOnPrecision", "shelfGraceEndsAt", "createdAt", "updatedAt", "book", "pastReadMembers"];
      ["id", "clubId", "state", "registeredAt", "archivedAt", "pastReadAt", "readOn", "readOnPrecision", "shelfGraceEndsAt", "createdAt", "updatedAt", "book", "pastReadMembers"]
    )
    and ($value.properties.state.type == "string")
    and ($value.properties.state.enum == ["available", "archived", "past_read"]);
  def club_action($value;$where):
    if $where == "top" then $value.properties.availableActions
    elif $where == "list" then $value.items.properties.availableActions
    elif $where == "club" then $value.properties.club.properties.availableActions
    else null end;
  def membership_action($value;$where):
    if $where == "top" then $value.properties.availableActions
    elif $where == "list" then $value.properties.memberships.items.properties.availableActions
    elif $where == "previous" then $value.properties.previousOwnerMembership.properties.availableActions
    elif $where == "new" then $value.properties.newOwnerMembership.properties.availableActions
    else null end;
  def invitation_status($value;$where):
    if $where == "top" then $value.properties.status
    elif $where == "invitation" then $value.properties.invitation.properties.status
    elif $where == "list" then $value.properties.invitations.items.properties.status
    else null end;
  def nullable_uri($value):
    (($value | type) == "object")
    and (($value.anyOf // []) | length == 2)
    and (([ $value.anyOf[] | select(.type == "string" and .format == "uri") ] | length) == 1)
    and (([ $value.anyOf[] | select(.type == "null") ] | length) == 1);
  def optional_boolean($value):
    (($value | type) == "object")
    and ($value.type == "boolean");
  def optional_property($schema;$name):
    (($schema.properties // {}) | has($name))
    and (((($schema.required // []) | index($name)) == null))
    and optional_boolean($schema.properties[$name]);

  # Every expected operation is checked using its operationId, path, method,
  # and success status. The check above proves the binding; this one proves the
  # selected response actually has the expected body/no-body shape.
  if all($expected[]; (operation(.id;.method;.path).operationId == .id)) then .
  else error("operation binding drift") end
  | if all($expected[]; . as $entry | ((operation($entry.id;$entry.method;$entry.path).responses // {}) | has($entry.status))) then .
    else error("operation success status drift") end
  # Club.availableActions is asserted at every response location in the deployed
  # contract, including the nested Club projection in a transfer result.
  | [
      ["listClubs","get","/v1/clubs","200","list"],
      ["getClub","get","/v1/clubs/{clubId}","200","top"],
      ["updateClub","patch","/v1/clubs/{clubId}","200","top"],
      ["closeClub","post","/v1/clubs/{clubId}/close","200","top"],
      ["reopenClub","post","/v1/clubs/{clubId}/reopen","200","top"],
      ["acceptClubInvitation","post","/v1/club-invitations/{token}/accept","200","top"],
      ["acceptClubInvitation","post","/v1/club-invitations/{token}/accept","201","top"],
      ["transferClubOwnership","post","/v1/clubs/{clubId}/ownership-transfer","200","club"]
    ] as $club_targets
  | if all($club_targets[]; exact_array_enum(club_action(schema(.[0];.[1];.[2];.[3]);.[4]); $club)) then .
    else error("Club.availableActions schema drift") end
  | if all($club_targets[]; club_projection(
      if .[4] == "club" then schema(.[0];.[1];.[2];.[3]).properties.club
      elif .[4] == "list" then schema(.[0];.[1];.[2];.[3]).items
      else schema(.[0];.[1];.[2];.[3]) end
    ; .[4])) then .
    else error("Club projection schema drift") end
  # Membership.availableActions is asserted for the list item, mutation result,
  # and both ownership-transfer membership projections.
  | [
      ["listClubMemberships","get","/v1/clubs/{clubId}/memberships","200","list"],
      ["promoteClubMembership","post","/v1/clubs/{clubId}/memberships/{membershipId}/promote","200","top"],
      ["demoteClubMembership","post","/v1/clubs/{clubId}/memberships/{membershipId}/demote","200","top"],
      ["blockClubMembership","post","/v1/clubs/{clubId}/memberships/{membershipId}/block","200","top"],
      ["unblockClubMembership","post","/v1/clubs/{clubId}/memberships/{membershipId}/unblock","200","top"],
      ["transferClubOwnership","post","/v1/clubs/{clubId}/ownership-transfer","200","previous"],
      ["transferClubOwnership","post","/v1/clubs/{clubId}/ownership-transfer","200","new"]
    ] as $membership_targets
  | if all($membership_targets[]; exact_array_enum(membership_action(schema(.[0];.[1];.[2];.[3]);.[4]); $membership)) then .
    else error("Membership.availableActions schema drift") end
  # Invitation.status is asserted in issue, list, and revoke responses.
  | [
      ["createClubInvitation","post","/v1/clubs/{clubId}/invitations","200","invitation"],
      ["createClubInvitation","post","/v1/clubs/{clubId}/invitations","201","invitation"],
      ["listClubInvitations","get","/v1/clubs/{clubId}/invitations","200","list"],
      ["revokeClubInvitation","post","/v1/clubs/{clubId}/invitations/{invitationId}/revoke","200","top"]
    ] as $invitation_targets
  | if all($invitation_targets[]; exact_string_enum(invitation_status(schema(.[0];.[1];.[2];.[3]);.[4]); $statuses)) then .
    else error("Invitation.status schema drift") end
  | [
      schema("listClubBooks";"get";"/v1/clubs/{clubId}/club-books";"200").properties.clubBooks.items,
      schema("createClubBook";"post";"/v1/clubs/{clubId}/club-books";"200"),
      schema("createClubBook";"post";"/v1/clubs/{clubId}/club-books";"201"),
      schema("createPastReadClubBook";"post";"/v1/clubs/{clubId}/past-reads";"200"),
      schema("createPastReadClubBook";"post";"/v1/clubs/{clubId}/past-reads";"201"),
      schema("finishClubBook";"post";"/v1/clubs/{clubId}/club-books/{clubBookId}/finish";"200"),
      schema("extendClubBookGrace";"post";"/v1/clubs/{clubId}/club-books/{clubBookId}/grace";"200"),
      schema("archiveClubBook";"post";"/v1/clubs/{clubId}/club-books/{clubBookId}/archive";"200"),
      schema("unarchiveClubBook";"post";"/v1/clubs/{clubId}/club-books/{clubBookId}/unarchive";"200")
    ] as $club_book_targets
  | if all($club_book_targets[]; club_book_terminal(.)) then .
    else error("ClubBook terminal projection schema drift") end
  # Past-read creation is a single idempotent command whose member completion
  # choice is intentionally closed: the client must not fall back to a legacy
  # payload that silently marks every member read.
  | (operation("createPastReadClubBook";"post";"/v1/clubs/{clubId}/past-reads").requestBody.content["application/json"].schema) as $past_read_body
  | if (($past_read_body.required | sort) == (["source", "externalId", "memberCompletion", "clientMutationId"] | sort)
      and (($past_read_body.properties | keys | sort) == (["source", "externalId", "readOn", "readOnPrecision", "memberCompletion", "rereadMembershipIds", "clientMutationId"] | sort))
      and (($past_read_body.properties.memberCompletion.oneOf | length) == 2)
      and (($past_read_body.properties.memberCompletion.oneOf | map(.properties.selection.enum[0]) | sort) == (["all_read", "some_not_read"] | sort))
      and (($past_read_body.properties.memberCompletion.oneOf | map(.additionalProperties) | unique) == [false])
      and (($past_read_body.properties.memberCompletion.oneOf | map(.required | sort) | sort) == ([["selection"], ["notReadMembershipIds", "selection"]] | sort))
      and ($past_read_body.properties.readOn.anyOf | map(.type) | sort == (["null", "string"] | sort))
      and ($past_read_body.properties.rereadMembershipIds.type == "array")
    ) then . else error("past-read creation request schema drift") end
  # Partial read dates: a progress page may carry a calendar date and its precision,
  # and the record history is ordered by recorded or read date.
  | (operation("recordReadingProgress";"post";"/v1/reading-records/{readingRecordId}/progress").requestBody.content["application/json"].schema) as $progress_body
  | (operation("getReadingRecord";"get";"/v1/reading-records/{readingRecordId}").parameters | map(select(.name == "order")) | first) as $history_order
  | if (($progress_body.required | sort) == (["page", "clientMutationId"] | sort)
      and (($progress_body.properties | keys | sort) == (["page", "annotation", "readAt", "readAtPrecision", "clientMutationId"] | sort))
      and ($progress_body.properties.readAt.anyOf | map(.type) | sort == (["null", "string"] | sort))
      and ($progress_body.properties.readAtPrecision."$ref" == "#/components/schemas/DatePrecision" or $progress_body.properties.readAtPrecision.enum == ["day", "month", "year"])
      and ($history_order.schema.enum == ["recorded", "read"])
    ) then . else error("progress read-date schema drift") end
  # Review projections are self-scoped by the backend. Keep the exact fields in
  # the contract so a client cannot accidentally surface another member record.
  | (schema("listPastReadReviews";"get";"/v1/clubs/{clubId}/past-read-reviews";"200")) as $review_page
  | (schema("resolvePastReadReview";"post";"/v1/clubs/{clubId}/past-read-reviews/{clubBookId}";"200")) as $review
  | if (($review_page.required | sort) == (["page", "limit", "hasNextPage", "reviews"] | sort)
      and (($review_page.properties | keys | sort) == (["page", "limit", "hasNextPage", "reviews"] | sort))
      and (($review_page.properties.reviews.items.required | sort) == (["clubBookId", "membershipId", "outcome", "pendingReview", "readingRecordId", "readOn", "readOnPrecision", "pastReadAt", "book"] | sort))
      and (($review_page.properties.reviews.items.properties | keys | sort) == (["clubBookId", "membershipId", "outcome", "pendingReview", "readingRecordId", "readOn", "readOnPrecision", "pastReadAt", "book"] | sort))
      and (($review.required | sort) == (["clubBookId", "membershipId", "outcome", "pendingReview", "readingRecordId", "readOn", "readOnPrecision", "pastReadAt", "book"] | sort))
    ) then . else error("past-read review projection schema drift") end
  | (operation("resolvePastReadReview";"post";"/v1/clubs/{clubId}/past-read-reviews/{clubBookId}").requestBody.content["application/json"].schema) as $review_body
  | if (($review_body.required | sort) == (["outcome", "clientMutationId"] | sort)
      and (($review_body.properties | keys | sort) == (["outcome", "clientMutationId"] | sort))
      and (($review_body.properties.outcome.enum | sort) == (["read", "not_read"] | sort))
    ) then . else error("past-read review request schema drift") end
  | (operation("confirmImportedReadingRecord";"post";"/v1/reading-records/{readingRecordId}/confirm-import").requestBody.content["application/json"].schema) as $confirm_body
  | if (($confirm_body.required | sort) == ["clientMutationId"]
      and (($confirm_body.properties | keys) == ["clientMutationId"])
      and (schema("confirmImportedReadingRecord";"post";"/v1/reading-records/{readingRecordId}/confirm-import";"200").properties.confirmationPending.type == "boolean")
    ) then . else error("confirm-import schema drift") end
  | ["200", "201"][] as $status
  | (schema("createClubInvitation";"post";"/v1/clubs/{clubId}/invitations";$status)) as $issued
  | if (($issued.required // []) | sort == (["invitation","token","shareUrl"] | sort)) then .
    else error("invitation issue response required fields drift") end
  | if (($issued.properties | keys | sort) == (["invitation","token","shareUrl"] | sort)) then .
    else error("invitation issue response properties drift") end
  | if nullable_uri($issued.properties.shareUrl) then .
    else error("invitation issue shareUrl schema drift") end
  | if (($issued.properties.invitation.required | sort) == (["id","clubId","creatorMembershipId","acceptedMembershipId","expiresAt","closedAt","closeReason","createdAt","status"] | sort)) then .
    else error("invitation issue nested Invitation schema drift") end
  | if (schema("acceptClubInvitation";"post";"/v1/club-invitations/{token}/accept";$status) | club_projection(.;"top")) then .
    else error("acceptClubInvitation response schema drift") end
  # Member-facing safety intake has a closed request shape: target identifiers
  # are the only evidence selectors and explanation is optional/capped.
  | (operation("createSafetyReport";"post";"/v1/safety/reports").requestBody.content["application/json"].schema) as $report_body
  | if (($report_body.required | sort) == (["target", "reason", "clientMutationId"] | sort)
      and (($report_body.properties | keys | sort) == (["target", "reason", "explanation", "clientMutationId"] | sort))
      and ($report_body.properties.explanation.type == "string")
      and ($report_body.properties.explanation.maxLength == 1000)
      and (($report_body.properties.reason.enum | sort) == (["harassment", "hate", "sexual_content", "threats", "privacy", "spam", "other"] | sort))
      and (($report_body.properties.target.oneOf | map(.properties.type.enum[0]) | sort) == (["shared_note", "page_reaction", "member_profile", "club_details", "community_note"] | sort))
      and (($report_body.properties.target.oneOf | map({type: .properties.type.enum[0], required: (.required | sort), properties: (.properties | keys | sort)}) | sort_by(.type)) == [
        {type:"club_details", required:["clubId","type"], properties:["clubId","type"]},
        {type:"community_note", required:["bookId","noteId","type"], properties:["bookId","noteId","type"]},
        {type:"member_profile", required:["clubId","membershipId","type"], properties:["clubId","membershipId","type"]},
        {type:"page_reaction", required:["clubBookId","clubId","membershipId","reactionId","type"], properties:["clubBookId","clubId","membershipId","reactionId","type"]},
        {type:"shared_note", required:["annotationId","clubBookId","clubId","membershipId","type"], properties:["annotationId","clubBookId","clubId","membershipId","type"]}
      ])
      and (($report_body.properties.target.oneOf | map(.additionalProperties) | unique) == [false])
    ) then . else error("safety report request schema drift") end
  | (schema("createSafetyReport";"post";"/v1/safety/reports";"201")) as $receipt
  | if (($receipt.required | sort) == (["reportId", "status", "submittedAt", "closedAt", "expiresAt"] | sort)
      and (($receipt.properties | keys | sort) == (["reportId", "status", "submittedAt", "closedAt", "expiresAt"] | sort))
      and (($receipt.properties.status.enum | sort) == (["open", "dismissed", "action_taken", "expired"] | sort))
      and (($receipt.properties.closedAt.anyOf | map(.type) | sort) == (["null", "string"] | sort))
    ) then . else error("safety report receipt schema drift") end
  | if (schema("getSafetyReport";"get";"/v1/safety/reports/{reportId}";"200") == $receipt) then .
    else error("getSafetyReport receipt schema drift") end
  # Restriction metadata is optional in every projection, so an omitted flag
  # remains the client-side false value while fresh masked responses can clear
  # cached names/images/notes.
  | if all([
      schema("getClub";"get";"/v1/clubs/{clubId}";"200"),
      schema("listClubs";"get";"/v1/clubs";"200").items,
      schema("createClub";"post";"/v1/clubs";"201"),
      schema("updateClub";"patch";"/v1/clubs/{clubId}";"200"),
      schema("listClubBookAnnotations";"get";"/v1/clubs/{clubId}/club-books/{clubBookId}/annotations";"200").properties.items.items,
      schema("getClubLeaderboard";"get";"/v1/clubs/{clubId}/leaderboard";"200").properties.entries.items.properties.user
    ][]; . as $s | if ($s.properties | has("notesRestricted")) then ($s.properties.notesRestricted.type == "boolean") else optional_property($s;"isRestricted") end) then .
    else error("restriction flag schema drift") end
  # Community rating is optional everywhere and carries only {average,count};
  # Community Notes are anonymous (no author fields) and paginated.
  | (schema("searchBooks";"get";"/v1/books/search";"200").properties.items.items) as $hit
  | if (($hit.required | index("communityRating")) == null
      and ($hit.properties.communityRating.properties | keys | sort) == ["average","count"]
      and ($hit.properties.communityRating.required | sort) == ["average","count"]
      and ($hit.required | index("existsLocally")) != null
    ) then . else error("search community rating schema drift") end
  | (schema("listBookCommunityNotes";"get";"/v1/books/{id}/community-notes";"200")) as $notes
  | (operation("listBookCommunityNotes";"get";"/v1/books/{id}/community-notes").parameters | map(select(.in=="query" and .name=="kind")) | length) as $kind_filter
  | if (($notes.required | sort) == (["hasNextPage","items","limit","page","total"])
      and ($notes.properties.items.items.required | sort) == (["createdAt","kind","noteId","restricted","text","updatedAt"])
      and ($notes.properties.items.items.properties | keys | sort) == (["createdAt","kind","noteId","restricted","text","updatedAt"])
      and $kind_filter == 1
    ) then . else error("community notes schema drift") end
  | (operation("createUserBookAnnotation";"post";"/v1/user-books/{userBookId}/annotations").requestBody.content["application/json"].schema) as $annotation_body
  | if (($annotation_body.properties.sharedWithCommunity.type == "boolean")
      and (($annotation_body.required | index("sharedWithCommunity")) == null)
    ) then . else error("annotation sharedWithCommunity request drift") end
  | true
' "${CONTRACT_FILE}" >/dev/null

echo "Bookclub API contract checks passed (operation bindings, Past Reads/import-review payloads, response statuses, Club/Membership/Invitation/Safety schemas, restriction flags, shareUrl, and accept projection)."
