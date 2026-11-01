#!/usr/bin/env python3
"""Small contract-shaped HTTP fixture for the native Maestro smoke suite.

The fixture is deliberately host-local and in-memory. It keeps the same state while an
app is relaunched, which lets smoke flows assert readback after a mutation without using
live accounts. It does not emit Authorization headers or fixture credentials in logs.
"""

from __future__ import annotations

import argparse
import json
import secrets
import socket
import threading
import uuid
from datetime import date, datetime, timedelta, timezone
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse
from zoneinfo import ZoneInfo, ZoneInfoNotFoundError


USER_ID = "00000000-0000-4000-8000-000000000001"
CLUB_ID = "00000000-0000-4000-8000-000000000002"
MEMBERSHIP_ID = "00000000-0000-4000-8000-000000000003"
BOOK_ID = "00000000-0000-4000-8000-000000000004"
USER_BOOK_ID = "00000000-0000-4000-8000-000000000005"
RECORD_ID = "00000000-0000-4000-8000-000000000006"
CREATED_CLUB_ID = "00000000-0000-4000-8000-000000000007"
INVITATION_ID = "00000000-0000-4000-8000-000000000008"
REACTION_ID = "00000000-0000-4000-8000-000000000009"
REVIEW_ID = "00000000-0000-4000-8000-000000000019"
# Books that carry community data. COMMUNITY_BOOK_ID has a rating (1 voter) and notes;
# CROWD_BOOK_ID has a rating (12 voters) and no notes. "field-guide-to-wonder" has neither.
COMMUNITY_BOOK_ID = "00000000-0000-4000-8000-00000000000a"
CROWD_BOOK_ID = "00000000-0000-4000-8000-00000000000b"
# Keep the fixture's onboarding response aligned with the current native clients.
# iOS ChangelogPresentation.currentSequence and Android CurrentSequence are both 3.
CURRENT_CHANGELOG_SEQUENCE = 3
CURRENT_TERMS_VERSION = "705e194f066bb38f2dfadf89d33183d4d1b1fde81dbc2492a32de9c1b5efdc90"
# The "terms-version-outdated" auth scenario publishes this revision after the first sign-up.
REVISED_TERMS_VERSION = "9c1f3a6e2b7d4058a1e6c3f9b2d7e4a0c5f8b1d6e9a2c7f0b3e8d5a1c6f9b2e4"
# Upper bound for holding the revised policy until a flow releases it (fixture-release-terms.js).
TERMS_HOLD_TIMEOUT_SECONDS = 60


MILESTONE_NOTIFICATIONS = {"enabled": True}


def engagement_settings(time_zone: str = "UTC") -> dict:
    return {
        "timeZone": time_zone,
        "streakReminderEnabled": True,
        "streakReminderLocalHour": 20,
        "newClubBookNotificationsEnabled": True,
        "milestoneNotificationEnabled": MILESTONE_NOTIFICATIONS["enabled"],
        "lastPresentedChangelogSequence": CURRENT_CHANGELOG_SEQUENCE,
        "leaderboardParticipationEnabled": True,
        "quietHoursEnabled": False,
    }


def account_today(time_zone: str) -> date:
    return datetime.now(ZoneInfo(time_zone)).date()


def reading_stats(time_zone: str = "UTC", today: date | None = None) -> dict:
    today = today or account_today(time_zone)
    return {
        "timeZone": time_zone,
        "asOfDate": today.isoformat(),
        "pagesAdvanced": 120,
        "activeDays": 3,
        "currentStreak": 3,
        "longestStreak": 3,
        "flameTier": "flame",
        "completedBooks": 0,
        "currentClubs": 0,
    }


def reading_calendar(query: dict, time_zone: str = "UTC") -> dict:
    """Three consecutive read days ending today: two books today, one yesterday, one before."""
    today = account_today(time_zone)
    book_a = {"bookId": BOOK_ID, "title": "A Field Guide to Wonder", "coverUrl": None}
    book_b = {"bookId": COMMUNITY_BOOK_ID, "title": "Community Reads", "coverUrl": None}
    days = [
        {"date": (today - timedelta(days=2)).isoformat(), "books": [book_a], "moreCount": 0, "pagesAdvanced": 18},
        {"date": (today - timedelta(days=1)).isoformat(), "books": [book_a], "moreCount": 0, "pagesAdvanced": 35},
        {"date": today.isoformat(), "books": [book_a, book_b], "moreCount": 0, "pagesAdvanced": 72},
    ]
    start = query.get("from", [None])[0]
    end = query.get("to", [None])[0]
    if start and end:
        days = [day for day in days if start <= day["date"] <= end]
    return {"days": days}


def book(external_id: str = "field-guide-to-wonder") -> dict:
    community = {}
    if external_id == "community-reads":
        community = {
            "id": COMMUNITY_BOOK_ID,
            "title": "Community Reads",
            "communityRating": {"average": 4.5, "count": 1},
        }
    return {
        "id": BOOK_ID,
        "source": "google_books",
        "externalId": external_id,
        "title": "A Field Guide to Wonder",
        "subtitle": None,
        "description": "A synthetic fixture book for native smoke tests.",
        "authors": ["Mara Vale"],
        "pageCount": 320,
        "publisher": "Bookclub Press",
        "publishedDate": "2026",
        "mainCategory": "Literary",
        "categories": ["Literary"],
        "coverImageUrl": None,
        "language": "en",
        "averageRating": None,
        "ratingsCount": None,
        "isbn10": None,
        "isbn13": None,
        **community,
    }


def community_search_items() -> list[dict]:
    base = {"source": "google_books", "subtitle": None, "description": None, "pageCount": 200,
            "publisher": "Bookclub Press", "publishedDate": "2026", "categories": [], "coverImageUrl": None,
            "language": "en", "averageRating": None, "ratingsCount": None, "isbn10": None, "isbn13": None,
            "existsLocally": True}
    return [
        {**base, "id": COMMUNITY_BOOK_ID, "externalId": "community-reads", "title": "Community Reads",
         "authors": ["Ines Rowe"], "communityRating": {"average": 4.5, "count": 1}},
        {**base, "id": CROWD_BOOK_ID, "externalId": "crowded-shelf", "title": "Crowded Shelf",
         "authors": ["Ines Rowe"], "communityRating": {"average": 3.5, "count": 12}},
    ]


def community_notes(book_id: str, page: int, limit: int = 20) -> dict:
    stamp = "2026-10-01T10:00:00Z"
    if book_id != COMMUNITY_BOOK_ID:
        return {"page": 1, "limit": limit, "hasNextPage": False, "total": 0, "items": []}
    notes = [
        {"noteId": "note-1", "text": "The ending changed how I read the first chapter.", "restricted": False, "createdAt": stamp, "updatedAt": stamp},
        {"noteId": "note-2", "text": None, "restricted": True, "createdAt": stamp, "updatedAt": stamp},
        {"noteId": "note-3", "text": "Third reader note.", "restricted": False, "createdAt": stamp, "updatedAt": stamp},
        {"noteId": "note-4", "text": "Fourth reader note.", "restricted": False, "createdAt": stamp, "updatedAt": stamp},
        {"noteId": "note-5", "text": "Fifth reader note.", "restricted": False, "createdAt": stamp, "updatedAt": stamp},
        {"noteId": "note-6", "text": "A slow start that pays off.", "restricted": False, "createdAt": stamp, "updatedAt": stamp},
        {"noteId": "note-7", "text": "Seventh reader note.", "restricted": False, "createdAt": stamp, "updatedAt": stamp},
    ]
    start = (page - 1) * limit
    return {
        "page": page,
        "limit": limit,
        "hasNextPage": start + limit < len(notes),
        "total": len(notes),
        "items": notes[start:start + limit],
    }


def planned_all(user_books: list[dict]) -> list[dict]:
    return [{"userBookId": item["id"], "bookId": item["book"]["id"], "title": item["book"]["title"], "coverImageUrl": None} for item in user_books]


def reading_goal_view(year: int, target: int | None, user_books: list[dict], time_zone: str, selected_ids: list[str]) -> dict:
    """The goal view for one year: nothing finished yet, planned books from the shelf."""
    today = account_today(time_zone)
    planned = [
        {
            "userBookId": item["id"],
            "bookId": item["book"]["id"],
            "title": item["book"]["title"],
            "coverImageUrl": None,
        }
        for item in user_books
        if item.get("plannedYear") == year
    ]
    return {
        "year": year,
        "targetBooks": target,
        "finishedCount": 0,
        "pace": None if target is None or year != today.year else {
            "expectedBooks": 0.0,
            "actualBooks": 0,
            "asOf": today.isoformat(),
        },
        "reachedAt": None,
        "plannedAndFinished": 0,
        "goalBooks": [{**item, "finishedInGoalYear": False} for item in planned_all(user_books) if item["userBookId"] in selected_ids],
        "finishedBooks": {"items": [], "page": 1, "limit": 20, "hasNextPage": False},
        "plannedBooks": {"items": planned, "page": 1, "limit": 20, "hasNextPage": False},
    }


def user_book(external_id: str = "field-guide-to-wonder") -> dict:
    return {
        "id": USER_BOOK_ID,
        "origin": "personal",
        "rating": None,
        "notes": [],
        "createdAt": "2026-09-22T00:00:00Z",
        "updatedAt": "2026-09-22T00:00:00Z",
        "book": book(external_id),
    }


def record(current_page: int = 0) -> dict:
    return {
        "id": RECORD_ID,
        "userBookId": USER_BOOK_ID,
        "entryMode": "direct",
        "origin": "direct",
        "status": "reading",
        "currentPage": current_page,
        "totalPagesSnapshot": 320,
        "startedAt": "2026-09-22T00:00:00Z",
        "pausedAt": None,
        "completedAt": None,
        "abandonedAt": None,
        "declaredCompletionDate": None,
        "confirmationPending": False,
        "createdAt": "2026-09-22T00:00:00Z",
        "updatedAt": f"2026-09-22T00:{len(STATE.progress_entries):02d}:00Z",
        "book": book(),
    }


def club(club_id: str = CLUB_ID, name: str = "Thursday readers") -> dict:
    return {
        "id": club_id,
        "name": name,
        "description": "A deterministic club used by the native smoke suite.",
        "image": None,
        "avatarPreset": None,
        "state": "open",
        "allowsReadingImport": True,
        "closedAt": None,
        "createdAt": "2026-09-22T00:00:00Z",
        "updatedAt": "2026-09-22T00:00:00Z",
        "viewerMembership": {
            "id": MEMBERSHIP_ID,
            "role": "owner",
            "state": "active",
            "joinedAt": "2026-09-22T00:00:00Z",
            "blockedAt": None,
            "createdAt": "2026-09-22T00:00:00Z",
            "updatedAt": "2026-09-22T00:00:00Z",
        },
        "availableActions": [
            "edit",
            "delete",
            "invite",
            "close",
            "reopen",
            "transfer_ownership",
            "leave",
        ],
        "summary": {
            "memberCount": 1,
            "bookCount": 1,
            "bookConnections": [],
            "viewerReading": None,
        },
    }


def insight_totals() -> dict:
    return {"booksFinished": 13, "pagesFinished": 4200, "dnfCount": 1, "averageDaysToFinish": 8.5,
            "longestBook": None, "shortestBook": None}


def advanced_stats(query: dict) -> dict:
    return {**insight_totals(), "timeZone": STATE.reading_time_zone,
            "from": query.get("from", ["2026-01-01"])[0], "to": query.get("to", ["2026-10-25"])[0],
            "genres": [{"name": "Fiction", "books": 8}], "authors": [{"name": "Synthetic Author", "books": 3}],
            "ratingDistribution": [{"rating": value / 2, "count": 2 if value == 8 else 0} for value in range(1, 11)],
            "monthly": [{"month": "2026-01", "books": 3, "pages": 840}],
            "goalHistory": [{"year": 2025, "targetBooks": 12, "finishedCount": 13, "reached": True}]}


def retrospectiva(year: int) -> dict:
    return {"year": year, "timeZone": STATE.reading_time_zone, "totals": insight_totals(),
            "goal": {"year": year, "targetBooks": 12, "finishedCount": 13, "reached": True},
            "topGenres": [{"name": "Fiction", "books": 8}], "topAuthors": [{"name": "Synthetic Author", "books": 3}],
            "bestRatedBook": None, "firstBook": None, "lastBook": None, "streakRecord": 14,
            "heatmap": [{"month": m, "activeDays": 4, "pagesAdvanced": 100} for m in range(1, 13)],
            "clubsReadWith": [{"clubId": CLUB_ID, "name": "Thursday readers", "readings": 2}]}


class FixtureState:
    def __init__(self) -> None:
        self.lock = threading.RLock()
        self.session_token = secrets.token_urlsafe(24)
        self.reset()

    def reset(self) -> None:
        with getattr(self, "lock", threading.RLock()):
            # Never leave a held Terms request from a previous flow waiting.
            if getattr(self, "terms_release", None) is not None:
                self.terms_release.set()
            if getattr(self, "goal_rollover_release", None) is not None:
                self.goal_rollover_release.set()
            self.perks_enabled = False
            self.unlocked_years: list[int] = []
            self.import_snapshot: dict | None = None
            self.import_rows: list[dict] = []
            self.import_evidence: list[dict] = []
            self.signed_in = False
            MILESTONE_NOTIFICATIONS["enabled"] = True
            self.auth_case = "default"
            self.age_confirmed = False
            self.age_requests: list[dict] = []
            self.auth_attempts: dict[str, int] = {}
            self.auth_replacement_release = threading.Event()
            self.user_books: list[dict] = []
            self.goal_badge_enabled = False
            self.goal_badge_earned = False
            self.goal_badge_seen = False
            self.reading_goal_targets: dict[int, int] = {}
            self.reading_goal_books: dict[int, list[str]] = {}
            self.goal_rollover_year: int | None = None
            self.goal_rollover_date: date | None = None
            self.goal_rollover_armed = False
            self.goal_rollover_active = False
            self.goal_rollover_started = threading.Event()
            self.goal_rollover_calendar = threading.Event()
            self.goal_rollover_release = threading.Event()
            self.goal_rollover_new_goal = threading.Event()
            self.reading_page = 0
            self.reading_time_zone = "UTC"
            self.reading_time_zone_events: list[dict] = []
            self.terms_version = CURRENT_TERMS_VERSION
            # Set when the revised policy is published; the Terms GET waits for release so a flow
            # can assert the reloading form without racing a timer.
            self.terms_release: threading.Event | None = None
            self.terms_sign_up_versions: list[str] = []
            # Adding a book creates only the user book (status "want to read"); a reading
            # record exists once the client posts /v1/user-books/{id}/reading-records.
            self.reading_started = False
            self.progress_entries: list[dict] = []
            self.clubs = [club()]
            self.reactions: list[dict] = []
            self.reviews: list[dict] = []
            self.avatar_preset: str | None = None
            self.account_export_request: dict | None = None
            self.account_export_attempts: list[dict] = []
            self.fail_next_path: str | None = None
            self.fail_sticky = False
            self.expire_next = False

    def page(self, key: str, values: list[dict]) -> dict:
        return {"items": values, "page": 1, "limit": 100, "hasNextPage": False}


STATE = FixtureState()


class FixtureHandler(BaseHTTPRequestHandler):
    server_version = "BookclubMaestroFixture/1"

    def log_message(self, fmt: str, *args: object) -> None:
        # BaseHTTPRequestHandler formats the request target into this message. A
        # target can contain an invitation or auth-link token, so keep it path-free.
        print("fixture: request", flush=True)

    def log_request(self, code: str = "-", size: str = "-") -> None:
        # Avoid the default request-line log, which includes the full target.
        print(f"fixture: response {code}", flush=True)

    def _write(self, status: int, payload: object | None = None, headers: dict | None = None) -> None:
        body = b"" if payload is None else json.dumps(payload, separators=(",", ":")).encode()
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Cache-Control", "no-store")
        for name, value in (headers or {}).items():
            self.send_header(name, value)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        if body:
            self.wfile.write(body)

    def _json_body(self) -> dict:
        length = int(self.headers.get("Content-Length", "0"))
        if length == 0:
            return {}
        try:
            value = json.loads(self.rfile.read(length))
        except (json.JSONDecodeError, UnicodeDecodeError):
            return {}
        return value if isinstance(value, dict) else {}

    def _authorized(self) -> bool:
        with STATE.lock:
            token = self.headers.get("Authorization", "")
            if token != f"Bearer {STATE.session_token}" or not STATE.signed_in:
                return False
            if STATE.expire_next:
                STATE.expire_next = False
                STATE.signed_in = False
                return False
            return True

    def _guard(self, path: str, authenticated: bool = True) -> bool:
        with STATE.lock:
            if STATE.fail_next_path and STATE.fail_next_path == path:
                if not STATE.fail_sticky:
                    STATE.fail_next_path = None
                self._write(503, {"code": "DATABASE_BAD_CONNECTION", "message": "fixture failure"})
                return False
        if authenticated and not self._authorized():
            self._write(401, {"code": "UNAUTHORIZED", "message": "fixture session expired"})
            return False
        return True

    def _auth_case(self) -> str:
        with STATE.lock:
            return STATE.auth_case

    def _next_auth_attempt(self, key: str) -> int:
        with STATE.lock:
            attempt = STATE.auth_attempts.get(key, 0) + 1
            STATE.auth_attempts[key] = attempt
            return attempt

    def _drop_transport(self) -> None:
        # Simulate a request that never receives an HTTP response. Auth-link UI
        # exposes Retry only for this transport condition, not for a server 500.
        self.close_connection = True
        try:
            self.connection.shutdown(socket.SHUT_RDWR)
        except OSError:
            pass
        self.connection.close()

    def _age(self) -> dict:
        with STATE.lock:
            required = self._auth_case() == "age-required" and not STATE.age_confirmed
        if required:
            return {
                "ageStatus": "required",
                "ageBand": "unknown",
                "ageAssurance": None,
                "canPurchase": False,
                "purchaseBlockReason": "AGE_REQUIRED",
            }
        return {
            "ageStatus": "complete",
            "ageBand": "16_17" if self._auth_case() == "age-required" else "18_plus",
            "ageAssurance": "self_declared",
            "canPurchase": False,
            "purchaseBlockReason": "AGE_ASSURANCE_INSUFFICIENT",
        }

    def _auth_user(self) -> dict:
        verified = self._auth_case() != "signed-in-unverified"
        return {
            "user": {
                "id": USER_ID,
                "name": "QA Reader",
                "email": "qa.reader@example.test",
                "emailVerified": verified,
                "image": None,
                "avatarPreset": STATE.avatar_preset,
            },
            "age": self._age(),
        }

    def do_GET(self) -> None:  # noqa: N802
        parsed = urlparse(self.path)
        path = parsed.path
        if path == "/__fixture/status":
            with STATE.lock:
                self._write(200, {"signedIn": STATE.signed_in, "userBooks": len(STATE.user_books),
                    "goalYears": sorted(STATE.reading_goal_targets)})
            return
        if path == "/__fixture/goal-badge-status":
            with STATE.lock: self._write(200, {"earned": STATE.goal_badge_earned, "seen": STATE.goal_badge_seen})
            return
        if path == "/__fixture/perks-evidence":
            with STATE.lock: self._write(200, {"events": STATE.import_evidence})
            return
        if path == "/__fixture/account-export-attempts":
            with STATE.lock:
                self._write(200, {"attempts": list(STATE.account_export_attempts)})
            return
        if path == "/__fixture/reading-timezone-evidence":
            with STATE.lock:
                self._write(200, {
                    "timeZone": STATE.reading_time_zone,
                    "events": list(STATE.reading_time_zone_events),
                })
            return
        if path == "/__fixture/terms-evidence":
            with STATE.lock:
                self._write(200, {
                    "currentVersion": STATE.terms_version,
                    "signUpVersions": list(STATE.terms_sign_up_versions),
                })
            return
        if path == "/v1/health":
            self._write(200, {"status": "ok"})
            return
        if path == "/v1/auth/terms":
            locale = parse_qs(parsed.query).get("locale", ["pt-BR"])[0]
            if locale not in {"pt-BR", "en-US"}:
                self._write(400, {"code": "BAD_REQUEST", "message": "unsupported locale"})
                return
            document_path = "/terms" if locale == "pt-BR" else "/terms/en"
            host = self.headers.get("Host", "127.0.0.1")
            with STATE.lock:
                release = STATE.terms_release
            if release is not None:
                # ThreadingHTTPServer: only this request waits.
                release.wait(TERMS_HOLD_TIMEOUT_SECONDS)
            with STATE.lock:
                version = STATE.terms_version
            self._write(200, {
                "version": version,
                "documentSha256": version,
                "effectiveDate": "2026-10-22",
                "url": f"http://{host}{document_path}?version={version}",
            })
            return
        if path == "/v1/auth/me":
            if not self._guard(path):
                return
            self._write(200, self._auth_user())
            return
        if not self._guard(path):
            return

        # The rollover flow pauses the old-year goal until the app has consumed
        # the new account date (proved by its new-year calendar request).
        with STATE.lock:
            rollover = STATE.goal_rollover_active
            old_year = STATE.goal_rollover_year
            goal_started = STATE.goal_rollover_started
            calendar_loaded = STATE.goal_rollover_calendar
            release_goal = STATE.goal_rollover_release
            new_goal = STATE.goal_rollover_new_goal
        if rollover and old_year is not None:
            if path == f"/v1/reading-goals/{old_year}":
                goal_started.set()
                release_goal.wait(60)
            elif path == "/v1/reading-stats":
                goal_started.wait(30)
            elif path == "/v1/reading-calendar" and parse_qs(parsed.query).get("from", [""])[0].startswith(str(old_year + 1)):
                calendar_loaded.set()
            elif path == f"/v1/reading-goals/{old_year + 1}":
                new_goal.set()

        with STATE.lock:
            if path == "/v1/entitlements":
                self._write(200, {"perks": {"advancedStats": STATE.perks_enabled, "retrospectiva": STATE.perks_enabled, "libraryImport": STATE.perks_enabled},
                    "account": {"limits": {"maxOpenOwnedClubs": 7, "maxTotalMemberships": 11}},
                    "clubs": [{"clubId": CLUB_ID, "limits": {"maxMembershipsPerClub": 24, "maxAvailableClubBooks": 12}}]})
            elif path == "/v1/advanced-stats":
                self._write(200, advanced_stats(parse_qs(parsed.query))) if STATE.perks_enabled else self._write(403, {"code": "PERK_REQUIRED", "message": "unavailable"})
            elif path == "/v1/retrospectiva/years":
                self._write(200, {"years": sorted(STATE.unlocked_years, reverse=True)})
            elif path == "/v1/retrospectiva":
                year = int(parse_qs(parsed.query).get("year", ["2025"])[0])
                if year not in STATE.unlocked_years and not STATE.perks_enabled:
                    self._write(403, {"code": "PERK_REQUIRED", "message": "unavailable"})
                elif year >= account_today(STATE.reading_time_zone).year:
                    self._write(403, {"code": "RETROSPECTIVA_LOCKED", "message": "not open yet"})
                else:
                    STATE.unlocked_years = sorted(set(STATE.unlocked_years + [year]), reverse=True)
                    self._write(200, retrospectiva(year))
            elif path.startswith("/v1/imports/"):
                if not STATE.perks_enabled:
                    self._write(403, {"code": "PERK_REQUIRED", "message": "unavailable"})
                elif STATE.import_snapshot is None:
                    self._write(404, {"code": "NOT_FOUND", "message": "not found"})
                elif path.endswith("/rows"):
                    page = int(parse_qs(parsed.query).get("page", ["1"])[0]); limit = int(parse_qs(parsed.query).get("limit", ["20"])[0])
                    start = (page - 1) * limit
                    STATE.import_evidence.append({"event": "rows", "page": page})
                    self._write(200, {"items": STATE.import_rows[start:start + limit], "page": page, "limit": limit, "hasNextPage": start + limit < len(STATE.import_rows)})
                else:
                    if STATE.import_snapshot["status"] in {"queued", "processing"}:
                        STATE.import_snapshot.update({"status": "needs_review", "processedRows": 3, "importedRows": 1})
                    if not STATE.user_books: STATE.user_books = [user_book()]
                    self._write(200, STATE.import_snapshot)
            elif path == "/v1/user-books":
                self._write(200, {"items": STATE.user_books, "page": 1, "limit": 100, "hasNextPage": False})
            elif path == "/v1/account/data-export":
                self._write(200, {"request": STATE.account_export_request})
            elif path == "/v1/reading-records":
                records = [record(STATE.reading_page)] if STATE.user_books and STATE.reading_started else []
                self._write(200, {"items": records, "page": 1, "limit": 100, "hasNextPage": False})
            elif path == f"/v1/reading-records/{RECORD_ID}":
                query = parse_qs(parsed.query)
                page = int(query.get("page", ["1"])[0])
                limit = int(query.get("limit", ["20"])[0])
                entries = list(reversed(STATE.progress_entries))
                if query.get("order", ["recorded"])[0] == "read":
                    # Dated entries first, newest read date first; undated entries last.
                    entries.sort(key=lambda entry: entry["readAt"] or "", reverse=True)
                start = (page - 1) * limit
                self._write(200, {
                    **record(STATE.reading_page),
                    "progressEntries": entries[start:start + limit],
                    "progressPage": page,
                    "progressLimit": limit,
                    "hasMoreProgress": start + limit < len(entries),
                })
            elif path == "/v1/clubs":
                self._write(200, STATE.clubs)
            elif path == "/v1/books/search":
                query = parse_qs(parsed.query).get("query", [""])[0].lower()
                item = {
                    **book(),
                    "id": None,
                    "externalId": "field-guide-to-wonder",
                    "source": "google_books",
                }
                items = [item] if not query or "field" in query or "wonder" in query else []
                if "community" in query:
                    items = community_search_items()
                self._write(200, {"items": items, "page": 1, "limit": 20, "hasNextPage": False})
            elif path.startswith("/v1/books/") and path.endswith("/community-notes"):
                book_id = path.split("/")[3]
                page = int(parse_qs(parsed.query).get("page", ["1"])[0])
                limit = int(parse_qs(parsed.query).get("limit", ["20"])[0])
                self._write(200, community_notes(book_id, page, limit))
            elif path == "/v1/badges":
                items = []
                if STATE.goal_badge_enabled:
                    items.append({"id": "first_reading_goal", "family": "first_events", "title": "First reading goal",
                        "description": "Create your first yearly reading goal.", "threshold": None, "active": True,
                        "earnedAt": "2026-01-01T12:00:00Z" if STATE.goal_badge_earned else None,
                        "seenAt": "2026-01-01T12:01:00Z" if STATE.goal_badge_seen else None})
                self._write(200, {"items": items, "families": []})
            elif path == "/v1/reading-stats":
                self._write(200, reading_stats(STATE.reading_time_zone, STATE.goal_rollover_date))
            elif path.startswith("/v1/reading-goals/"):
                year = int(path.rsplit("/", 1)[-1])
                self._write(200, reading_goal_view(
                    year, STATE.reading_goal_targets.get(year), STATE.user_books, STATE.reading_time_zone, STATE.reading_goal_books.get(year, [])))
            elif path == "/v1/reading-calendar":
                self._write(200, reading_calendar(parse_qs(parsed.query), STATE.reading_time_zone))
            elif path == "/v1/engagement-settings":
                STATE.reading_time_zone_events.append({"event": "settings.get"})
                self._write(200, engagement_settings(STATE.reading_time_zone))
            elif path.startswith("/v1/user-books/") and path.endswith("/annotations"):
                self._write(200, {"items": STATE.reviews, "page": 1, "limit": 100, "hasNextPage": False})
            elif path.startswith("/v1/user-books/") and path.endswith("/reactions"):
                self._write(200, {"items": STATE.reactions, "page": 1, "limit": 100, "hasNextPage": False})
            elif path == f"/v1/user-books/{USER_BOOK_ID}":
                self._write(200, STATE.user_books[0] if STATE.user_books else user_book())
            elif path.startswith("/v1/clubs/") and path.endswith("/memberships"):
                self._write(200, {"memberships": [{"id": MEMBERSHIP_ID, "clubId": CLUB_ID, "role": "owner", "state": "active", "joinedAt": "2026-09-22T00:00:00Z", "blockedAt": None, "createdAt": "2026-09-22T00:00:00Z", "updatedAt": "2026-09-22T00:00:00Z", "user": {"id": USER_ID, "name": "QA Reader", "image": None}, "availableActions": []}], "policy": None})
            elif path.startswith("/v1/clubs/") and path.endswith("/club-books"):
                self._write(200, {"clubBooks": [], "policy": None, "page": 1, "limit": 100, "hasNextPage": False})
            elif path.startswith("/v1/clubs/") and path.endswith("/readings"):
                self._write(200, {"readings": [], "page": 1, "limit": 100, "hasNextPage": False})
            elif path.startswith("/v1/clubs/") and path.endswith("/shared-reading-rounds"):
                self._write(200, {"rounds": [], "page": 1, "limit": 100, "hasNextPage": False})
            elif path.startswith("/v1/clubs/") and path.endswith("/shared-reading-polls"):
                self._write(200, {"polls": [], "page": 1, "limit": 100, "hasNextPage": False})
            elif path.startswith("/v1/clubs/") and path.endswith("/invitations"):
                self._write(200, {"invitations": [], "page": 1, "limit": 100, "hasNextPage": False})
            elif path.startswith("/v1/clubs/") and path.endswith("/past-read-reviews"):
                self._write(200, {"reviews": [], "page": 1, "limit": 100, "hasNextPage": False})
            elif path.startswith("/v1/clubs/"):
                self._write(200, next((item for item in STATE.clubs if item["id"] == path.rsplit("/", 1)[-1]), club()))
            else:
                print("fixture: unexpected GET route", flush=True)
                self._write(500, {"code": "INTERNAL_SERVER_ERROR", "message": "unexpected fixture request"})

    def do_POST(self) -> None:  # noqa: N802
        parsed = urlparse(self.path)
        path = parsed.path
        if path == "/__fixture/reset":
            STATE.reset()
            self._write(204)
            return
        if path.startswith("/__fixture/goal-rollover/"):
            action = path.rsplit("/", 1)[-1]
            with STATE.lock:
                if action == "prepare":
                    # Keep the synthetic date in the API's editable range on every host date.
                    year = datetime.now(timezone.utc).year + 1
                    STATE.goal_rollover_year = year
                    STATE.goal_rollover_date = date(year, 12, 31)
                    self._write(200, {"nextYear": year + 1})
                    return
                if action == "arm" and STATE.goal_rollover_year is not None:
                    STATE.goal_rollover_armed = True
                    self._write(200, {})
                    return
                goal_started = STATE.goal_rollover_started
                calendar_loaded = STATE.goal_rollover_calendar
                release_goal = STATE.goal_rollover_release
                new_goal = STATE.goal_rollover_new_goal
            if action == "release" and calendar_loaded.wait(15) and goal_started.is_set():
                release_goal.set()
                self._write(200, {})
            elif action == "await" and new_goal.wait(15):
                self._write(200, {})
            else:
                self._write(409, {"code": "GOAL_ROLLOVER_NOT_OBSERVED"})
            return
        if path == "/__fixture/restricted-club":
            with STATE.lock:
                STATE.clubs[0].update({"name": "Private Club Identity Sentinel", "isRestricted": True})
                STATE.clubs[0]["availableActions"].append("close_club")
            self._write(204)
            return
        if path == "/__fixture/goal-badge":
            with STATE.lock: STATE.goal_badge_enabled = True
            self._write(204)
            return
        if path == "/__fixture/perks":
            body = self._json_body()
            with STATE.lock:
                STATE.perks_enabled = body.get("enabled") is True
                STATE.unlocked_years = [2024] if body.get("lapsed") is True else []
            self._write(204)
            return
        if path == "/v1/imports":
            if not self._guard(path): return
            length = int(self.headers.get("Content-Length", "0"))
            raw = self.rfile.read(min(length, 4194304 + 1024))
            # Only safe metadata is retained. Synthetic external file bytes are discarded.
            valid = b'name="file"; filename="goodreads.csv"' in raw and b'Title' in raw
            if not valid:
                self._write(400, {"code": "BAD_REQUEST", "message": "invalid fixture multipart"}); return
            with STATE.lock:
                if not STATE.perks_enabled:
                    self._write(403, {"code": "PERK_REQUIRED", "message": "unavailable"}); return
                STATE.import_rows = [{"id": "00000000-0000-4000-8000-0000000000a" + str(i), "rowNumber": i + 1,
                    "title": "A Field Guide to Wonder" if i == 1 else "Synthetic unmatched book", "author": "Synthetic Author",
                    "isbn13": None, "isbn10": None, "rating": 0, "shelf": "read", "reason": "no_match"} for i in (1, 2)]
                STATE.import_snapshot = {"id": "00000000-0000-4000-8000-0000000000f0", "source": "goodreads", "status": "queued",
                    "totalRows": 3, "processedRows": 0, "importedRows": 0, "skippedRows": 0, "unmatchedRows": 2,
                    "failureCode": None, "createdAt": "2026-10-25T00:00:00Z", "completedAt": None}
                STATE.import_evidence.append({"event": "upload", "bytes": length, "benignFilename": True})
                self._write(202, STATE.import_snapshot)
            return
        if path == "/__fixture/release-terms":
            with STATE.lock:
                if STATE.terms_release is not None:
                    STATE.terms_release.set()
            self._write(204)
            return
        if path == "/__fixture/arm-reading-timezone":
            body = self._json_body()
            time_zone = body.get("timeZone")
            try:
                if not isinstance(time_zone, str) or not time_zone:
                    raise ZoneInfoNotFoundError
                ZoneInfo(time_zone)
            except (ZoneInfoNotFoundError, ValueError):
                self._write(400, {"code": "BAD_REQUEST", "message": "invalid fixture time zone"})
                return
            with STATE.lock:
                STATE.reading_time_zone = time_zone
                STATE.reading_time_zone_events.clear()
            self._write(204)
            return
        if path == "/__fixture/auth":
            scenario = parse_qs(parsed.query).get("scenario", ["default"])[0]
            allowed = {
                "default",
                "signed-in-unverified",
                "sign-in-invalid",
                "sign-in-unverified",
                "sign-up-failure",
                "sign-up-retry",
                "terms-version-outdated",
                "reset-request-retry",
                "verification-resend-rate-limit",
                "verification-resend-retry",
                "account-verification-failure",
                "verification-confirm-retry",
                "link-replacement",
                "reset-confirm-retry",
                "delete-invalid-password",
                "delete-club-owner",
                "sign-out-unauthorized",
                "under-16",
                "age-required",
            }
            if scenario not in allowed:
                self._write(400, {"code": "BAD_REQUEST", "message": "unknown fixture auth scenario"})
                return
            with STATE.lock:
                STATE.auth_case = scenario
                STATE.auth_attempts.clear()
                STATE.auth_replacement_release.clear()
            self._write(204)
            return
        if path == "/__fixture/fail-next":
            target = parse_qs(parsed.query).get("path", [""])[0]
            with STATE.lock:
                STATE.fail_next_path = target or None
                STATE.fail_sticky = parse_qs(parsed.query).get("sticky", [""])[0] == "1"
            self._write(204)
            return
        if path == "/__fixture/expire":
            with STATE.lock:
                STATE.expire_next = True
            self._write(204)
            return
        if path == "/__fixture/account-export-cooldown":
            body = self._json_body()
            if body != {"seconds": 30}:
                self._write(400, {"code": "BAD_REQUEST", "message": "invalid export cooldown fixture"})
                return
            now = datetime.now(timezone.utc)
            with STATE.lock:
                STATE.account_export_request = {
                    "id": "00000000-0000-4000-8000-0000000000e0",
                    "format": "json",
                    "status": "sent",
                    "requestedAt": (now - timedelta(seconds=2)).isoformat().replace("+00:00", "Z"),
                    "nextAllowedAt": (now + timedelta(seconds=30)).isoformat().replace("+00:00", "Z"),
                    "completedAt": (now - timedelta(seconds=1)).isoformat().replace("+00:00", "Z"),
                    "failureCode": None,
                }
            self._write(204)
            return
        if path == "/v1/account/data-export":
            if not self._guard(path):
                return
            body = self._json_body()
            if set(body) != {"format", "clientMutationId"} or body.get("format") not in {"csv", "json"}:
                self._write(400, {"code": "BAD_REQUEST", "message": "invalid export request"})
                return
            mutation_id = body.get("clientMutationId")
            try:
                uuid.UUID(str(mutation_id))
            except (ValueError, TypeError, AttributeError):
                self._write(400, {"code": "BAD_REQUEST", "message": "invalid export request"})
                return
            now = datetime.now(timezone.utc)
            with STATE.lock:
                STATE.account_export_attempts.append({
                    "format": body["format"],
                    "clientMutationId": mutation_id,
                })
                previous = STATE.account_export_request
                if previous is not None:
                    previous_deadline = datetime.fromisoformat(previous["nextAllowedAt"].replace("Z", "+00:00"))
                    if previous_deadline > now:
                        self._write(429, {"code": "RATE_LIMITED", "message": "fixture export cooldown is active"})
                        return
                STATE.account_export_request = {
                    "id": "00000000-0000-4000-8000-0000000000e1",
                    "format": body["format"],
                    "status": "sent",
                    "requestedAt": now.isoformat().replace("+00:00", "Z"),
                    "nextAllowedAt": (now + timedelta(hours=24)).isoformat().replace("+00:00", "Z"),
                    "completedAt": now.isoformat().replace("+00:00", "Z"),
                    "failureCode": None,
                }
                self._write(200, {"request": STATE.account_export_request})
            return
        if path == "/v1/auth/sign-up":
            if not self._guard(path, authenticated=False):
                return
            if self._auth_case() == "under-16":
                self._write(403, {"code": "AGE_UNDER_MINIMUM", "message": "You must be 16 or older."})
                return
            if self._auth_case() == "sign-up-failure":
                self._write(500, {"code": "INTERNAL_SERVER_ERROR", "message": "fixture signup failure"})
                return
            if self._auth_case() == "sign-up-retry" and self._next_auth_attempt(path) == 1:
                self._write(500, {"code": "INTERNAL_SERVER_ERROR", "message": "fixture signup failure"})
                return
            if self._auth_case() == "terms-version-outdated":
                accepted = self._json_body().get("acceptedTermsVersion")
                with STATE.lock:
                    STATE.terms_sign_up_versions.append(str(accepted))
                    # The Terms change between acceptance and submit: the first sign-up
                    # publishes the revision and holds its reload until the flow releases it.
                    if STATE.terms_version != REVISED_TERMS_VERSION:
                        STATE.terms_version = REVISED_TERMS_VERSION
                        STATE.terms_release = threading.Event()
                    if accepted != STATE.terms_version:
                        self._write(409, {
                            "code": "TERMS_VERSION_OUTDATED",
                            "message": "The Terms changed. Review the current version and try again.",
                        })
                        return
            self._write(202)
            return
        if path == "/v1/auth/sign-in":
            if not self._guard(path, authenticated=False):
                return
            body = self._json_body()
            if self._auth_case() == "sign-in-invalid" or body.get("email") == "invalid@example.test":
                self._write(401, {"code": "INVALID_EMAIL_OR_PASSWORD", "message": "fixture sign-in failure"})
                return
            if self._auth_case() == "sign-in-unverified" or body.get("email") == "unverified@example.test":
                self._write(403, {"code": "EMAIL_NOT_VERIFIED", "message": "fixture email is not verified"})
                return
            with STATE.lock:
                STATE.signed_in = True
                # This synthetic address selects the empty-club branch. It is a fixture
                # selector, never a real credential or bearer value.
                if body.get("email") == "qa.club-owner@example.test":
                    STATE.clubs = []
            self._write(200, self._auth_user(), {"Set-Auth-Token": STATE.session_token})
            return
        if path == "/v1/auth/sign-out":
            if not self._guard(path):
                return
            if self._auth_case() == "sign-out-unauthorized":
                with STATE.lock:
                    STATE.signed_in = False
                self._write(401, {"code": "UNAUTHORIZED", "message": "fixture session already gone"})
                return
            with STATE.lock:
                STATE.signed_in = False
            self._write(200)
            return
        if path == "/v1/auth/password-reset":
            if not self._guard(path, authenticated=False):
                return
            if self._auth_case() == "reset-request-retry" and self._next_auth_attempt(path) == 1:
                self._write(500, {"code": "INTERNAL_SERVER_ERROR", "message": "fixture reset request failure"})
                return
            self._write(202)
            return
        if path == "/v1/auth/email-verification/resend":
            if not self._guard(path, authenticated=False):
                return
            scenario = self._auth_case()
            if scenario == "verification-resend-rate-limit" and self._next_auth_attempt(path) == 1:
                self._write(429, {"code": "TOO_MANY_REQUESTS", "message": "fixture resend cooldown"}, {"Retry-After": "15"})
                return
            if scenario == "verification-resend-retry" and self._next_auth_attempt(path) == 1:
                self._write(500, {"code": "INTERNAL_SERVER_ERROR", "message": "fixture resend failure"})
                return
            self._write(202)
            return
        if path == "/v1/auth/email-verification":
            if not self._guard(path):
                return
            if self._auth_case() == "account-verification-failure" and self._next_auth_attempt(path) == 1:
                self._write(500, {"code": "INTERNAL_SERVER_ERROR", "message": "fixture account verification failure"})
                return
            self._write(202)
            return
        if path == "/v1/auth/email-verification/confirm":
            if not self._guard(path, authenticated=False):
                return
            scenario = self._auth_case()
            body = self._json_body()
            token = str(body.get("token", ""))
            if scenario == "link-replacement" and token == "fixture-verification-first":
                # Hold link A until link B has been submitted so the client can prove
                # a late completion from the replaced route cannot repaint the screen.
                STATE.auth_replacement_release.wait(timeout=8)
                self._write(400, {"code": "INVALID_TOKEN", "message": "fixture replaced link is stale"})
                return
            if scenario == "link-replacement" and token == "fixture-verification-second":
                STATE.auth_replacement_release.set()
                self._write(204)
                return
            if scenario == "verification-confirm-retry" and self._next_auth_attempt(path) == 1:
                self._drop_transport()
                return
            if token.endswith("-expired"):
                self._write(400, {"code": "TOKEN_EXPIRED", "message": "fixture token expired"})
                return
            if token.endswith("-invalid"):
                self._write(400, {"code": "INVALID_TOKEN", "message": "fixture token invalid"})
                return
            self._write(204)
            return
        if path == "/v1/auth/password-reset/confirm":
            if not self._guard(path, authenticated=False):
                return
            scenario = self._auth_case()
            if scenario == "reset-confirm-retry" and self._next_auth_attempt(path) == 1:
                self._drop_transport()
                return
            body = self._json_body()
            token = str(body.get("token", ""))
            if token.endswith("-expired"):
                self._write(400, {"code": "TOKEN_EXPIRED", "message": "fixture token expired"})
                return
            if token.endswith("-invalid"):
                self._write(400, {"code": "INVALID_TOKEN", "message": "fixture token invalid"})
                return
            self._write(204)
            with STATE.lock:
                STATE.signed_in = False
            return
        if not self._guard(path):
            return

        body = self._json_body()
        with STATE.lock:
            if path == "/v1/user-books":
                external_id = str(body.get("externalId", "field-guide-to-wonder"))
                if not STATE.user_books:
                    STATE.user_books.append(user_book(external_id))
                self._write(201, STATE.user_books[0])
            elif path.startswith("/v1/user-books/") and path.endswith("/reading-records"):
                STATE.reading_started = True
                STATE.reading_time_zone_events.append({"event": "reading.start"})
                self._write(201, record(STATE.reading_page))
            elif path.startswith("/v1/reading-records/") and path.endswith("/progress"):
                STATE.reading_page = int(body.get("currentPage", body.get("page", 0)))
                STATE.progress_entries.append({
                    "id": f"00000000-0000-4000-8000-0000000002{len(STATE.progress_entries):02d}",
                    "page": STATE.reading_page,
                    "recordedAt": f"2026-09-22T00:{len(STATE.progress_entries):02d}:00Z",
                    "readAt": body.get("readAt"),
                    "readAtPrecision": body.get("readAtPrecision", "day"),
                })
                STATE.reading_time_zone_events.append({"event": "reading.progress"})
                self._write(200, record(STATE.reading_page))
            elif path.startswith("/v1/user-books/") and path.endswith("/annotations"):
                if STATE.reviews:
                    self._write(409, {"code": "REVIEW_ALREADY_EXISTS", "message": "A review already exists for this book."})
                else:
                    review = {"annotationId": REVIEW_ID, "ownerUserBookId": USER_BOOK_ID, "readingRecordId": None, "kind": "review", "text": body.get("text", ""), "reaction": None, "visibility": "all_clubs", "clubBookIds": [], "page": None, "totalPagesSnapshot": None, "sharedWithCommunity": bool(body.get("sharedWithCommunity", False)), "migratedTextLength": None, "createdAt": "2026-09-22T00:00:00Z", "updatedAt": "2026-09-22T00:00:00Z"}
                    STATE.reviews.append(review)
                    self._write(201, review)
            elif path.startswith("/v1/user-books/") and "/pages/" in path and path.endswith("/reactions"):
                reaction = {"reactionId": REACTION_ID, "bookPage": 1, "bookPageEnd": None, "visibility": body.get("visibility", "private"), "content": body.get("content", {"kind": "text", "text": "Fixture reaction"}), "clubBookIds": [], "createdAt": "2026-09-22T00:00:00Z", "updatedAt": "2026-09-22T00:00:00Z"}
                STATE.reactions.append(reaction)
                self._write(201, reaction)
            elif path == "/v1/clubs":
                new_club = club(CREATED_CLUB_ID, str(body.get("name", "Smoke club")))
                STATE.clubs.insert(0, new_club)
                self._write(201, new_club)
            elif path.startswith("/v1/clubs/") and path.endswith("/invitations"):
                self._write(201, {"id": INVITATION_ID, "clubId": path.split("/")[3], "creatorMembershipId": MEMBERSHIP_ID, "acceptedMembershipId": None, "expiresAt": "2026-12-31T00:00:00Z", "closedAt": None, "closeReason": None, "createdAt": "2026-09-22T00:00:00Z", "status": "open", "shareUrl": "bookclub://invite"})
            elif path.startswith("/v1/club-invitations/") and path.endswith("/accept"):
                self._write(200, STATE.clubs[0])
            elif path.startswith("/v1/badges/") and path.endswith("/seen"):
                if path.split("/")[3] == "first_reading_goal": STATE.goal_badge_seen = True
                self._write(200, {"id": path.split("/")[3], "seenAt": "2026-09-22T00:00:00Z"})
            elif path.startswith("/v1/engagement-settings"):
                self._write(200, engagement_settings(STATE.reading_time_zone))
            else:
                print("fixture: unexpected POST route", flush=True)
                self._write(500, {"code": "INTERNAL_SERVER_ERROR", "message": "unexpected fixture request"})

    def do_PUT(self) -> None:  # noqa: N802
        parsed = urlparse(self.path)
        path = parsed.path
        if not self._guard(path):
            return
        body = self._json_body()
        if path == "/v1/auth/age":
            if self._auth_case() == "under-16":
                self._write(403, {"code": "AGE_UNDER_MINIMUM", "message": "You must be 16 or older."})
                return
            with STATE.lock:
                STATE.age_requests.append(body)
                STATE.age_confirmed = True
            self._write(200, {"age": self._age()})
            return
        if path == "/v1/auth/age-signal":
            with STATE.lock:
                STATE.age_requests.append(body)
            self._write(200, {"age": self._age()})
            return
        if path.startswith("/v1/reading-goals/"):
            year = int(path.rsplit("/", 1)[-1])
            with STATE.lock:
                if year < account_today(STATE.reading_time_zone).year:
                    self._write(409, {"code": "READING_GOAL_YEAR_READ_ONLY", "message": "Past years are read-only."})
                    return
                target = len(body["selectedBookIds"]) if "selectedBookIds" in body else int(body.get("targetBooks", 0))
                if target > 0:
                    if STATE.goal_badge_enabled and year not in STATE.reading_goal_targets:
                        STATE.goal_badge_earned = True
                    STATE.reading_goal_targets[year] = target
                    if "selectedBookIds" in body:
                        STATE.reading_goal_books[year] = body["selectedBookIds"]
                else:
                    STATE.reading_goal_targets.pop(year, None)
                    STATE.reading_goal_books.pop(year, None)
                if STATE.goal_rollover_armed and STATE.goal_rollover_year == year:
                    STATE.goal_rollover_armed = False
                    STATE.goal_rollover_active = True
                    STATE.goal_rollover_date = date(year + 1, 1, 1)
                self._write(200, reading_goal_view(
                    year, STATE.reading_goal_targets.get(year), STATE.user_books, STATE.reading_time_zone, STATE.reading_goal_books.get(year, [])))
            return
        print("fixture: unexpected PUT route", flush=True)
        self._write(500, {"code": "INTERNAL_SERVER_ERROR", "message": "unexpected fixture request"})

    def do_PATCH(self) -> None:  # noqa: N802
        parsed = urlparse(self.path)
        path = parsed.path
        if not self._guard(path):
            return
        body = self._json_body()
        with STATE.lock:
            if path.startswith("/v1/imports/") and "/rows/" in path:
                row_id = path.rsplit("/", 1)[-1]
                if not STATE.perks_enabled:
                    self._write(403, {"code": "PERK_REQUIRED", "message": "unavailable"}); return
                if not STATE.import_snapshot or not any(r["id"] == row_id for r in STATE.import_rows):
                    self._write(404, {"code": "NOT_FOUND", "message": "not found"}); return
                STATE.import_rows = [r for r in STATE.import_rows if r["id"] != row_id]
                key = "skippedRows" if body.get("action") == "skip" else "importedRows"
                STATE.import_snapshot[key] += 1
                STATE.import_snapshot["unmatchedRows"] = len(STATE.import_rows)
                STATE.import_snapshot["status"] = "needs_review" if STATE.import_rows else "completed"
                if not STATE.import_rows: STATE.import_snapshot["completedAt"] = "2026-10-25T00:00:01Z"
                STATE.import_evidence.append({"event": "row-action", "action": body.get("action")})
                self._write(200, STATE.import_snapshot)
            elif path == "/v1/auth/account":
                if "avatarPreset" in body:
                    STATE.avatar_preset = body.get("avatarPreset")
                self._write(200, {"user": {"id": USER_ID, "name": body.get("name", "QA Reader"), "email": "qa.reader@example.test", "emailVerified": True, "image": None, "avatarPreset": STATE.avatar_preset}})
            elif path.startswith("/v1/user-books/") and "/annotations/" in path and STATE.reviews:
                review = STATE.reviews[0]
                for key in ("text", "sharedWithCommunity"):
                    if key in body:
                        review[key] = body[key]
                self._write(200, review)
            elif path == f"/v1/user-books/{USER_BOOK_ID}":
                if STATE.user_books and "plannedYear" in body:
                    STATE.user_books[0]["plannedYear"] = body["plannedYear"]
                self._write(200, STATE.user_books[0] if STATE.user_books else user_book())
            elif path == "/v1/engagement-settings":
                if isinstance(body.get("milestoneNotificationEnabled"), bool):
                    MILESTONE_NOTIFICATIONS["enabled"] = body["milestoneNotificationEnabled"]
                if "timeZone" in body:
                    time_zone = body.get("timeZone")
                    try:
                        if not isinstance(time_zone, str) or not time_zone:
                            raise ZoneInfoNotFoundError
                        ZoneInfo(time_zone)
                    except (ZoneInfoNotFoundError, ValueError):
                        STATE.reading_time_zone_events.append({"event": "settings.patch.rejected"})
                        self._write(400, {"code": "BAD_REQUEST", "message": "invalid time zone"})
                        return
                    STATE.reading_time_zone = time_zone
                    STATE.reading_time_zone_events.append({
                        "event": "settings.patch",
                        "timeZone": time_zone,
                    })
                self._write(200, engagement_settings(STATE.reading_time_zone))
            else:
                print("fixture: unexpected PATCH route", flush=True)
                self._write(500, {"code": "INTERNAL_SERVER_ERROR", "message": "unexpected fixture request"})

    def do_DELETE(self) -> None:  # noqa: N802
        parsed = urlparse(self.path)
        path = parsed.path
        if not self._guard(path):
            return
        body = self._json_body()
        with STATE.lock:
            if path.startswith("/v1/user-books/") and "/annotations/" in path:
                STATE.reviews.clear()
            elif path.startswith("/v1/user-books/") and "/reactions/" in path:
                STATE.reactions.clear()
            elif path == f"/v1/user-books/{USER_BOOK_ID}":
                STATE.user_books.clear()
                STATE.reading_started = False
            elif path == "/v1/push-installations/current":
                # Sign-out removes the synthetic device registration before the
                # session is cleared. The fixture has no device state to retain.
                pass
            elif path == "/v1/auth/account":
                if STATE.auth_case == "delete-invalid-password":
                    self._write(400, {"code": "INVALID_PASSWORD", "message": "fixture password mismatch"})
                    return
                if STATE.auth_case == "delete-club-owner":
                    self._write(409, {"code": "CLUB_OWNERSHIP_TRANSFER_REQUIRED", "message": "fixture account owns a club"})
                    return
                if not body.get("password"):
                    self._write(400, {"code": "BAD_REQUEST", "message": "password required"})
                    return
                STATE.signed_in = False
            else:
                print("fixture: unexpected DELETE route", flush=True)
                self._write(500, {"code": "INTERNAL_SERVER_ERROR", "message": "unexpected fixture request"})
                return
        self._write(204)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=38765)
    args = parser.parse_args()
    server = ThreadingHTTPServer((args.host, args.port), FixtureHandler)
    print(f"fixture: listening on {args.host}:{args.port}", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
