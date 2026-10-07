#!/usr/bin/env bash
# Prints the absolute paths of the Maestro flows to run, one per line.
#
#   select-flows.sh <ios|android> [options]
#     --suite smoke|regression   Required tag (default: smoke; regression with --since). Every flow is `regression`.
#     --flow  a,b                Explicit flow names (with or without .yaml). Overrides --suite.
#     --since <git-ref>          Only flows touched since <ref> (committed, staged, unstaged,
#                                untracked). Infrastructure changes widen the selection, see below.
#
# A flow is eligible for a platform only when it carries the `platform-<platform>` tag.
# `--since` widening: a changed .maestro/helpers/* file selects every flow that references it;
# a change to .maestro/config.yaml, scripts/maestro/fixture_server.py or scripts/maestro/*.js
# selects every eligible flow in the suite.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
PLATFORM="${1:?usage: select-flows.sh <ios|android> [--suite S] [--flow F] [--since REF]}"
shift
[[ "$PLATFORM" == "ios" || "$PLATFORM" == "android" ]] || { echo "platform must be ios or android" >&2; exit 2; }
SUITE=""; FLOWS=""; SINCE=""
while [[ $# -gt 0 ]]; do
  case "$1" in
    --suite) SUITE="$2"; shift 2 ;;
    --flow) FLOWS="$2"; shift 2 ;;
    --since) SINCE="$2"; shift 2 ;;
    *) echo "unknown option: $1" >&2; exit 2 ;;
  esac
done

[[ -n "$SUITE" ]] || { [[ -n "$SINCE" ]] && SUITE=regression || SUITE=smoke; }

# Tags are the `- tag` lines of the front matter, before the first `---`.
tags_of() { awk '/^---[[:space:]]*$/ {exit} /^[[:space:]]*-[[:space:]]+/ {sub(/^[[:space:]]*-[[:space:]]+/, ""); print}' "$1"; }
has_tag() { tags_of "$1" | grep -qx -- "$2"; }
all_flows() { for f in "$ROOT"/.maestro/*.yaml; do [[ "$(basename "$f")" == "config.yaml" ]] || echo "$f"; done; }
eligible() { has_tag "$1" "platform-$PLATFORM" && has_tag "$1" "$SUITE"; }

if [[ -n "$FLOWS" ]]; then
  IFS=',' read -ra NAMES <<<"$FLOWS"
  for name in "${NAMES[@]}"; do
    [[ "$name" == *.yaml ]] || name="${name}.yaml"
    [[ "$name" != */* ]] || { echo "flow names must not contain a path: $name" >&2; exit 2; }
    f="$ROOT/.maestro/$name"
    [[ -f "$f" ]] || { echo "Maestro flow not found: $name" >&2; exit 2; }
    has_tag "$f" "platform-$PLATFORM" || { echo "skipping $name: not tagged platform-$PLATFORM" >&2; continue; }
    echo "$f"
  done
  exit 0
fi

if [[ -z "$SINCE" ]]; then
  all_flows | while read -r f; do if eligible "$f"; then echo "$f"; fi; done
  exit 0
fi

git -C "$ROOT" rev-parse --verify --quiet "${SINCE}^{commit}" >/dev/null \
  || { echo "--since: unknown git ref: $SINCE" >&2; exit 2; }
CHANGED="$( { git -C "$ROOT" diff --name-only "$SINCE" -- .maestro scripts/maestro;
              git -C "$ROOT" ls-files -o --exclude-standard -- .maestro scripts/maestro; } | sort -u)"
WIDEN=0
SELECTED=""
HELPERS=" "   # basenames of changed helpers plus helpers that (transitively) include them
while read -r path; do
  [[ -n "$path" ]] || continue
  case "$path" in
    .maestro/helpers/*) HELPERS+="$(basename "$path") " ;;
    .maestro/config.yaml|scripts/maestro/fixture_server.py|scripts/maestro/*.js) WIDEN=1 ;;
    .maestro/*.yaml) if [[ -f "$ROOT/$path" ]]; then SELECTED+="$ROOT/$path"$'\n'; fi ;;
  esac
done <<<"$CHANGED"
# True when file $2 runs helper $1 (`file: helpers/x.yaml`; inside helpers/ the path is relative: `file: x.yaml`).
refs() { grep -Eq "file:[[:space:]]*(\./)?(helpers/)?$1([[:space:]]|\$)" "$2"; }
# Resolve helper references transitively (helper -> helper -> ... -> flow).
grew=1
while [[ "$grew" == "1" ]]; do
  grew=0
  for h in "$ROOT"/.maestro/helpers/*.yaml; do
    hb="$(basename "$h")"
    [[ "$HELPERS" != *" $hb "* ]] || continue
    for known in $HELPERS; do
      if refs "$known" "$h"; then HELPERS+="$hb "; grew=1; break; fi
    done
  done
done
for known in $HELPERS; do
  while read -r f; do if refs "$known" "$f"; then SELECTED+="$f"$'\n'; fi; done < <(all_flows)
done
if [[ "$WIDEN" == "1" ]]; then
  SELECTED="$(all_flows)"
fi
printf '%s' "$SELECTED" | sort -u | while read -r f; do if [[ -n "$f" ]] && eligible "$f"; then echo "$f"; fi; done
exit 0
