#!/usr/bin/env python3
"""Assert that the account-export Maestro flow posted one JSON request UUID."""

import json
import sys
import uuid


def main() -> None:
    attempts = json.load(sys.stdin).get("attempts")
    if not isinstance(attempts, list) or len(attempts) != 1:
        raise SystemExit(f"expected one export POST, got {len(attempts) if isinstance(attempts, list) else 'invalid'}")

    attempt = attempts[0]
    if attempt.get("format") != "json":
        raise SystemExit("expected the JSON format action to create the export")
    try:
        uuid.UUID(attempt["clientMutationId"])
    except (KeyError, TypeError, ValueError) as error:
        raise SystemExit("export POST did not include a valid mutation UUID") from error

    print("account-export fixture verified: one JSON POST with one mutation UUID")


if __name__ == "__main__":
    main()
