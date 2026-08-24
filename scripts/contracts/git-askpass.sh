#!/usr/bin/env bash

set -euo pipefail

case "${1:-}" in
  *Username*)
    printf '%s\n' "x-access-token"
    ;;
  *)
    # Git reads the token through this helper; it is never part of a process argv
    # and this helper intentionally emits no diagnostics.
    printf '%s\n' "${BOOKCLUB_API_READ_TOKEN:?BOOKCLUB_API_READ_TOKEN is required}"
    ;;
esac
