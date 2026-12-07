"""
PushUp Slayer Backend Server (Python 3.11 + PostgreSQL/Aiven or SQLite fallback).

Provides persistent authentication, public warrior profiles, username search,
friend requests, squad creation (1,000+ push-ups gate), group & direct chats,
leaderboard rankings, story progression, match completion, and automatic
54-badge achievement evaluation.

Environment variables:
    DATABASE_URL      PostgreSQL URI (e.g. Aiven Service URI with ?sslmode=require).
                      When omitted, falls back to local SQLite at PUSHUP_SLAYER_DB.
    PUSHUP_SLAYER_DB  SQLite file path fallback (default: backend/pushup_slayer.db).
    PORT              HTTP port injected by Render (default: 8080).

Run:
    python backend/server.py
"""

from __future__ import annotations

from contextlib import contextmanager
import hashlib
import hmac
import json
import os
import re
import secrets
import sqlite3
import threading
import time
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from typing import Any, Iterator
from urllib import error as url_error, request as url_request
from urllib.parse import parse_qs, unquote, urlparse

DB_LOCK = threading.Lock()
DEFAULT_HOST = os.environ.get("SERVER_HOST", "0.0.0.0")
DEFAULT_PORT = int(os.environ.get("PORT", os.environ.get("SERVER_PORT", "8080")))
DEFAULT_DATABASE_URL = os.environ.get("DATABASE_URL", "").strip()
DEFAULT_DB_PATH = os.environ.get(
    "PUSHUP_SLAYER_DB",
    os.path.join(os.path.dirname(os.path.abspath(__file__)), "pushup_slayer.db"),
)
DEFAULT_KEEPALIVE_ENABLED = os.environ.get("KEEPALIVE_ENABLED", "true").strip().lower() not in ("0", "false", "no")
DEFAULT_KEEPALIVE_INTERVAL_SEC = max(30, int(os.environ.get("KEEPALIVE_INTERVAL_SEC", "600")))
_RENDER_EXTERNAL_URL = os.environ.get("RENDER_EXTERNAL_URL", "").strip().rstrip("/")
DEFAULT_SELF_PING_URL = (
    os.environ.get("SELF_PING_URL", "").strip()
    or (f"{_RENDER_EXTERNAL_URL}/health" if _RENDER_EXTERNAL_URL else "")
)
SQUAD_UNLOCK_PUSHUPS = 1000

STORY_QUESTS: dict[str, dict[str, Any]] = {
    "stage_1": {"stage_number": 1, "sets": 1, "reps_per_set": 10, "max_bad": None, "xp": 250, "coins": 40},
    "stage_2": {"stage_number": 2, "sets": 2, "reps_per_set": 8, "max_bad": None, "xp": 350, "coins": 60},
    "stage_3": {"stage_number": 3, "sets": 2, "reps_per_set": 12, "max_bad": None, "xp": 480, "coins": 85},
    "stage_4": {"stage_number": 4, "sets": 3, "reps_per_set": 10, "max_bad": None, "xp": 620, "coins": 110},
    "stage_5": {"stage_number": 5, "sets": 3, "reps_per_set": 12, "max_bad": None, "xp": 800, "coins": 145},
    "stage_6": {"stage_number": 6, "sets": 4, "reps_per_set": 12, "max_bad": None, "xp": 1050, "coins": 185},
    "stage_7": {"stage_number": 7, "sets": 4, "reps_per_set": 15, "max_bad": 6, "xp": 1400, "coins": 240},
    "stage_8": {"stage_number": 8, "sets": 4, "reps_per_set": 20, "max_bad": 8, "xp": 2000, "coins": 400},
}


def normalize_postgres_url(raw_url: str) -> str:
    url = raw_url.strip()
    if not url:
        return ""
    if url.startswith("postgres://"):
        url = "postgresql://" + url[len("postgres://"):]
    if "sslmode=" not in url:
        separator = "&" if "?" in url else "?"
        url = f"{url}{separator}sslmode=require"
    return url


def hash_password(password: str, salt: str | None = None) -> str:
    actual_salt = salt or secrets.token_hex(16)
    digest = hashlib.pbkdf2_hmac(
        "sha256",
        password.encode("utf-8"),
        actual_salt.encode("utf-8"),
        100_000,
    ).hex()
    return f"{actual_salt}${digest}"


def verify_password(password: str, stored_hash: str) -> bool:
    if "$" not in stored_hash:
        return False
    salt, expected = stored_hash.split("$", 1)
    candidate = hash_password(password, salt=salt)
    return hmac.compare_digest(candidate, f"{salt}${expected}")


def dm_channel_id(user_a: str, user_b: str) -> str:
    first, second = sorted([user_a.lower(), user_b.lower()])
    return f"dm:{first}:{second}"


def slugify_squad_id(name: str) -> str:
    base = re.sub(r"[^a-z0-9]+", "_", name.strip().lower()).strip("_")
    suffix = secrets.token_hex(3)
    return f"squad_{base[:24] or 'team'}_{suffix}"


def evaluate_badges_for_user(
    total_reps: int,
    personal_best: int,
    wins: int,
    streak: int,
    completed_story: set[str],
    friends_count: int,
    groups_count: int,
    match_valid_reps: int = 0,
    match_bad_reps: int = 0,
    match_duration_sec: int = 0,
    match_sets: int = 1,
    daily_wins: int = 0,
    voice_enabled: bool = True,
    existing: set[str] | None = None,
) -> set[str]:
    unlocked = set(existing or set())

    # 1. Rep Volume (10)
    volume_thresholds = [
        ("rep_1", 1), ("rep_25", 25), ("rep_100", 100), ("rep_250", 250), ("rep_500", 500),
        ("rep_1000", 1000), ("rep_2500", 2500), ("rep_5000", 5000), ("rep_10000", 10000), ("rep_25000", 25000),
    ]
    for badge_id, req in volume_thresholds:
        if total_reps >= req:
            unlocked.add(badge_id)

    # 2. Personal Best / Single-Session Set (8)
    pb_thresholds = [
        ("pb_10", 10), ("pb_15", 15), ("pb_20", 20), ("pb_30", 30),
        ("pb_40", 40), ("pb_50", 50), ("pb_60", 60), ("pb_75", 75),
    ]
    for badge_id, req in pb_thresholds:
        if personal_best >= req:
            unlocked.add(badge_id)

    # 3. Combat & Victory Milestones (8)
    win_thresholds = [
        ("win_1", 1), ("win_3", 3), ("win_10", 10), ("win_25", 25),
        ("win_50", 50), ("win_100", 100),
    ]
    for badge_id, req in win_thresholds:
        if wins >= req:
            unlocked.add(badge_id)
    if match_valid_reps >= 10 and match_bad_reps == 0:
        unlocked.add("win_flawless")
    if match_valid_reps >= 12 and match_duration_sec > 0:
        unlocked.add("win_pace_breaker")

    # 4. Streaks & Daily Challenges (8)
    streak_thresholds = [
        ("streak_1", 1), ("streak_3", 3), ("streak_7", 7), ("streak_14", 14), ("streak_30", 30),
    ]
    for badge_id, req in streak_thresholds:
        if streak >= req:
            unlocked.add(badge_id)
    if daily_wins >= 1:
        unlocked.add("daily_spark")
    if daily_wins >= 3:
        unlocked.add("daily_triple")
    if daily_wins >= 5:
        unlocked.add("daily_warlord")

    # 5. Form & Precision Mastery (8)
    if match_valid_reps >= 5 and match_bad_reps <= 1:
        unlocked.add("form_lockout")
    if match_valid_reps >= 10 and match_bad_reps <= 2:
        unlocked.add("form_deep")
    if match_valid_reps >= 15 and match_bad_reps == 0:
        unlocked.add("form_zero_waste")
    total_attempts = match_valid_reps + match_bad_reps
    accuracy = 100 if total_attempts == 0 else int((match_valid_reps * 100) / total_attempts)
    if match_valid_reps >= 20 and accuracy >= 90:
        unlocked.add("form_perfect")
    if match_valid_reps >= 25 and 1 <= match_duration_sec <= 60:
        unlocked.add("form_speed_25")
    if match_duration_sec >= 90 and match_valid_reps >= 15:
        unlocked.add("form_endurance_90")
    if match_valid_reps >= 10 and voice_enabled:
        unlocked.add("form_coach")
    if match_valid_reps >= 12 and accuracy >= 95:
        unlocked.add("form_steady_plank")

    # 6. Story & Social Milestones (12)
    for stage_num in range(1, 9):
        if f"stage_{stage_num}" in completed_story:
            unlocked.add(f"story_{stage_num}")
    if match_sets >= 2:
        unlocked.add("sets_double")
    if match_sets >= 4:
        unlocked.add("sets_quad")
    if friends_count >= 1 or groups_count >= 1:
        unlocked.add("social_ally")
    if len(unlocked) >= 25:
        unlocked.add("meta_collector_25")

    return unlocked


class _CompatCursor:
    def __init__(self, raw_cur: Any, is_postgres: bool) -> None:
        self._cur = raw_cur
        self._is_pg = is_postgres

    def execute(self, sql: str, params: tuple[Any, ...] | list[Any] = ()) -> "_CompatCursor":
        actual_sql = sql.replace("?", "%s") if self._is_pg else sql
        self._cur.execute(actual_sql, params)
        return self

    def executescript(self, sql: str) -> None:
        if self._is_pg:
            self._cur.execute(sql)
        else:
            self._cur.executescript(sql)

    def fetchone(self) -> Any:
        return self._cur.fetchone()

    def fetchall(self) -> list[Any]:
        return self._cur.fetchall()

    def insert_and_get_id(self, sql: str, params: tuple[Any, ...] | list[Any]) -> int:
        if self._is_pg:
            actual_sql = sql.replace("?", "%s").rstrip().rstrip(";") + " RETURNING id"
            self._cur.execute(actual_sql, params)
            row = self._cur.fetchone()
            return int(row["id"])
        self._cur.execute(sql, params)
        return int(self._cur.lastrowid)


class BackendDatabase:
    def __init__(
        self,
        db_path: str = DEFAULT_DB_PATH,
        database_url: str = DEFAULT_DATABASE_URL,
    ) -> None:
        self.database_url = normalize_postgres_url(database_url)
        self.is_postgres = bool(self.database_url)
        self.db_path = db_path
        self.conn: Any = self._connect()
        self._init_schema()

    def _connect(self) -> Any:
        if self.is_postgres:
            import psycopg2
            import psycopg2.extras

            return psycopg2.connect(
                self.database_url,
                cursor_factory=psycopg2.extras.RealDictCursor,
                connect_timeout=15,
            )
        os.makedirs(os.path.dirname(os.path.abspath(self.db_path)), exist_ok=True)
        conn = sqlite3.connect(self.db_path, check_same_thread=False)
        conn.row_factory = sqlite3.Row
        return conn

    def _ensure_connection(self) -> None:
        if not self.is_postgres:
            return
        if self.conn is None or getattr(self.conn, "closed", 0) != 0:
            self.conn = self._connect()
            return
        try:
            with self.conn.cursor() as probe:
                probe.execute("SELECT 1")
            self.conn.commit()
        except Exception:
            try:
                self.conn.close()
            except Exception:
                pass
            self.conn = self._connect()

    @contextmanager
    def _session(self, write: bool = False) -> Iterator[_CompatCursor]:
        with DB_LOCK:
            self._ensure_connection()
            cur = _CompatCursor(self.conn.cursor(), self.is_postgres)
            try:
                yield cur
                if write or self.is_postgres:
                    self.conn.commit()
            except Exception:
                try:
                    self.conn.rollback()
                except Exception:
                    pass
                raise

    def close(self) -> None:
        with DB_LOCK:
            if self.conn is not None:
                try:
                    self.conn.close()
                except Exception:
                    pass
                self.conn = None

    def _init_schema(self) -> None:
        with self._session(write=True) as cur:
            if self.is_postgres:
                cur.executescript(
                    """
                    CREATE TABLE IF NOT EXISTS users (
                        id SERIAL PRIMARY KEY,
                        username TEXT NOT NULL UNIQUE,
                        display_name TEXT NOT NULL,
                        password_hash TEXT NOT NULL,
                        level INTEGER NOT NULL DEFAULT 1,
                        xp_current INTEGER NOT NULL DEFAULT 0,
                        xp_for_next_level INTEGER NOT NULL DEFAULT 2000,
                        rating INTEGER NOT NULL DEFAULT 1200,
                        wins INTEGER NOT NULL DEFAULT 0,
                        losses INTEGER NOT NULL DEFAULT 0,
                        current_streak INTEGER NOT NULL DEFAULT 0,
                        total_reps_count INTEGER NOT NULL DEFAULT 0,
                        pushup_personal_best INTEGER NOT NULL DEFAULT 0,
                        coins INTEGER NOT NULL DEFAULT 0,
                        daily_wins INTEGER NOT NULL DEFAULT 0,
                        created_at BIGINT NOT NULL
                    );
                    CREATE UNIQUE INDEX IF NOT EXISTS idx_users_username_lower ON users (LOWER(username));

                    CREATE TABLE IF NOT EXISTS sessions (
                        token TEXT PRIMARY KEY,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        created_at BIGINT NOT NULL
                    );

                    CREATE TABLE IF NOT EXISTS user_badges (
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        badge_id TEXT NOT NULL,
                        unlocked_at BIGINT NOT NULL,
                        PRIMARY KEY (user_id, badge_id)
                    );

                    CREATE TABLE IF NOT EXISTS story_progress (
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        quest_id TEXT NOT NULL,
                        best_reps INTEGER NOT NULL DEFAULT 0,
                        completed_at BIGINT NOT NULL,
                        PRIMARY KEY (user_id, quest_id)
                    );

                    CREATE TABLE IF NOT EXISTS friendships (
                        id SERIAL PRIMARY KEY,
                        requester_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        addressee_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        status TEXT NOT NULL CHECK (status IN ('pending', 'accepted', 'declined')),
                        created_at BIGINT NOT NULL,
                        UNIQUE (requester_id, addressee_id)
                    );

                    CREATE TABLE IF NOT EXISTS groups (
                        id TEXT PRIMARY KEY,
                        name TEXT NOT NULL UNIQUE,
                        description TEXT NOT NULL,
                        creator_id INTEGER REFERENCES users(id) ON DELETE SET NULL,
                        active_now INTEGER NOT NULL DEFAULT 1,
                        created_at BIGINT NOT NULL DEFAULT 0
                    );
                    CREATE UNIQUE INDEX IF NOT EXISTS idx_groups_name_lower ON groups (LOWER(name));

                    CREATE TABLE IF NOT EXISTS group_members (
                        group_id TEXT NOT NULL REFERENCES groups(id) ON DELETE CASCADE,
                        user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        joined_at BIGINT NOT NULL,
                        PRIMARY KEY (group_id, user_id)
                    );

                    CREATE TABLE IF NOT EXISTS messages (
                        id SERIAL PRIMARY KEY,
                        channel_id TEXT NOT NULL,
                        sender_id INTEGER NOT NULL,
                        sender_name TEXT NOT NULL,
                        text TEXT NOT NULL,
                        created_at BIGINT NOT NULL
                    );
                    CREATE INDEX IF NOT EXISTS idx_messages_channel ON messages (channel_id, created_at, id);

                    CREATE TABLE IF NOT EXISTS match_history (
                        id SERIAL PRIMARY KEY,
                        user_id INTEGER NOT NULL,
                        mode TEXT NOT NULL,
                        exercise_name TEXT NOT NULL,
                        duration_sec INTEGER NOT NULL,
                        valid_reps INTEGER NOT NULL,
                        invalid_attempts INTEGER NOT NULL,
                        story_quest_id TEXT,
                        xp_earned INTEGER NOT NULL,
                        coins_earned INTEGER NOT NULL,
                        won INTEGER NOT NULL,
                        created_at BIGINT NOT NULL
                    );

                    CREATE TABLE IF NOT EXISTS db_keepalive (
                        id TEXT PRIMARY KEY,
                        word TEXT NOT NULL,
                        created_at BIGINT NOT NULL
                    );

                    CREATE TABLE IF NOT EXISTS matchmaking_queue (
                        user_id INTEGER PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
                        duration_sec INTEGER NOT NULL,
                        status TEXT NOT NULL DEFAULT 'waiting',
                        match_id TEXT,
                        last_seen_at BIGINT NOT NULL,
                        created_at BIGINT NOT NULL
                    );

                    CREATE TABLE IF NOT EXISTS live_matches (
                        id TEXT PRIMARY KEY,
                        player1_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        player2_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                        duration_sec INTEGER NOT NULL,
                        player1_reps INTEGER NOT NULL DEFAULT 0,
                        player2_reps INTEGER NOT NULL DEFAULT 0,
                        player1_finished INTEGER NOT NULL DEFAULT 0,
                        player2_finished INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL DEFAULT 'active',
                        created_at BIGINT NOT NULL,
                        updated_at BIGINT NOT NULL
                    );
                    """
                )
            else:
                cur.executescript(
                    """
                    CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        username TEXT NOT NULL UNIQUE COLLATE NOCASE,
                        display_name TEXT NOT NULL,
                        password_hash TEXT NOT NULL,
                        level INTEGER NOT NULL DEFAULT 1,
                        xp_current INTEGER NOT NULL DEFAULT 0,
                        xp_for_next_level INTEGER NOT NULL DEFAULT 2000,
                        rating INTEGER NOT NULL DEFAULT 1200,
                        wins INTEGER NOT NULL DEFAULT 0,
                        losses INTEGER NOT NULL DEFAULT 0,
                        current_streak INTEGER NOT NULL DEFAULT 0,
                        total_reps_count INTEGER NOT NULL DEFAULT 0,
                        pushup_personal_best INTEGER NOT NULL DEFAULT 0,
                        coins INTEGER NOT NULL DEFAULT 0,
                        daily_wins INTEGER NOT NULL DEFAULT 0,
                        created_at INTEGER NOT NULL
                    );

                    CREATE TABLE IF NOT EXISTS sessions (
                        token TEXT PRIMARY KEY,
                        user_id INTEGER NOT NULL,
                        created_at INTEGER NOT NULL,
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                    );

                    CREATE TABLE IF NOT EXISTS user_badges (
                        user_id INTEGER NOT NULL,
                        badge_id TEXT NOT NULL,
                        unlocked_at INTEGER NOT NULL,
                        PRIMARY KEY (user_id, badge_id),
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                    );

                    CREATE TABLE IF NOT EXISTS story_progress (
                        user_id INTEGER NOT NULL,
                        quest_id TEXT NOT NULL,
                        best_reps INTEGER NOT NULL DEFAULT 0,
                        completed_at INTEGER NOT NULL,
                        PRIMARY KEY (user_id, quest_id),
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                    );

                    CREATE TABLE IF NOT EXISTS friendships (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        requester_id INTEGER NOT NULL,
                        addressee_id INTEGER NOT NULL,
                        status TEXT NOT NULL CHECK (status IN ('pending', 'accepted', 'declined')),
                        created_at INTEGER NOT NULL,
                        UNIQUE (requester_id, addressee_id),
                        FOREIGN KEY (requester_id) REFERENCES users(id) ON DELETE CASCADE,
                        FOREIGN KEY (addressee_id) REFERENCES users(id) ON DELETE CASCADE
                    );

                    CREATE TABLE IF NOT EXISTS groups (
                        id TEXT PRIMARY KEY,
                        name TEXT NOT NULL UNIQUE COLLATE NOCASE,
                        description TEXT NOT NULL,
                        creator_id INTEGER,
                        active_now INTEGER NOT NULL DEFAULT 1,
                        created_at INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY (creator_id) REFERENCES users(id) ON DELETE SET NULL
                    );

                    CREATE TABLE IF NOT EXISTS group_members (
                        group_id TEXT NOT NULL,
                        user_id INTEGER NOT NULL,
                        joined_at INTEGER NOT NULL,
                        PRIMARY KEY (group_id, user_id),
                        FOREIGN KEY (group_id) REFERENCES groups(id) ON DELETE CASCADE,
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                    );

                    CREATE TABLE IF NOT EXISTS messages (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        channel_id TEXT NOT NULL,
                        sender_id INTEGER NOT NULL,
                        sender_name TEXT NOT NULL,
                        text TEXT NOT NULL,
                        created_at INTEGER NOT NULL
                    );

                    CREATE TABLE IF NOT EXISTS match_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER NOT NULL,
                        mode TEXT NOT NULL,
                        exercise_name TEXT NOT NULL,
                        duration_sec INTEGER NOT NULL,
                        valid_reps INTEGER NOT NULL,
                        invalid_attempts INTEGER NOT NULL,
                        story_quest_id TEXT,
                        xp_earned INTEGER NOT NULL,
                        coins_earned INTEGER NOT NULL,
                        won INTEGER NOT NULL,
                        created_at INTEGER NOT NULL
                    );

                    CREATE TABLE IF NOT EXISTS db_keepalive (
                        id TEXT PRIMARY KEY,
                        word TEXT NOT NULL,
                        created_at INTEGER NOT NULL
                    );

                    CREATE TABLE IF NOT EXISTS matchmaking_queue (
                        user_id INTEGER PRIMARY KEY,
                        duration_sec INTEGER NOT NULL,
                        status TEXT NOT NULL DEFAULT 'waiting',
                        match_id TEXT,
                        last_seen_at INTEGER NOT NULL,
                        created_at INTEGER NOT NULL,
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                    );

                    CREATE TABLE IF NOT EXISTS live_matches (
                        id TEXT PRIMARY KEY,
                        player1_id INTEGER NOT NULL,
                        player2_id INTEGER NOT NULL,
                        duration_sec INTEGER NOT NULL,
                        player1_reps INTEGER NOT NULL DEFAULT 0,
                        player2_reps INTEGER NOT NULL DEFAULT 0,
                        player1_finished INTEGER NOT NULL DEFAULT 0,
                        player2_finished INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL DEFAULT 'active',
                        created_at INTEGER NOT NULL,
                        updated_at INTEGER NOT NULL,
                        FOREIGN KEY (player1_id) REFERENCES users(id) ON DELETE CASCADE,
                        FOREIGN KEY (player2_id) REFERENCES users(id) ON DELETE CASCADE
                    );
                    """
                )
                cols = {r["name"] for r in cur.execute("PRAGMA table_info(groups)").fetchall()}
                if "creator_id" not in cols:
                    cur.execute("ALTER TABLE groups ADD COLUMN creator_id INTEGER")
                if "created_at" not in cols:
                    cur.execute("ALTER TABLE groups ADD COLUMN created_at INTEGER NOT NULL DEFAULT 0")

    def run_keepalive_crud(self, word: str | None = None) -> dict[str, Any]:
        """Insert a random word, read it back, then delete it so Aiven/DB stays active and clean."""
        pulse_id = f"pulse_{secrets.token_hex(8)}"
        pulse_word = (word or f"slayer_pulse_{secrets.token_hex(4)}").strip()
        now = int(time.time())
        with self._session(write=True) as cur:
            cur.execute(
                """
                INSERT INTO db_keepalive (id, word, created_at)
                VALUES (?, ?, ?)
                ON CONFLICT (id) DO UPDATE SET word = EXCLUDED.word, created_at = EXCLUDED.created_at
                """,
                (pulse_id, pulse_word, now),
            )
            read_row = cur.execute(
                "SELECT id, word, created_at FROM db_keepalive WHERE id = ?",
                (pulse_id,),
            ).fetchone()
            cur.execute("DELETE FROM db_keepalive WHERE id = ?", (pulse_id,))
            cur.execute("DELETE FROM db_keepalive WHERE created_at < ?", (now - 3600,))
            remaining_row = cur.execute("SELECT COUNT(*) AS cnt FROM db_keepalive").fetchone()
            remaining = int(remaining_row["cnt"]) if remaining_row else 0
            verified = bool(read_row is not None and read_row["word"] == pulse_word)
            return {
                "ok": verified,
                "database": "postgresql" if self.is_postgres else "sqlite",
                "word": pulse_word,
                "verifiedRead": verified,
                "deleted": True,
                "remainingRows": remaining,
                "timestamp": now,
            }

    def _compute_global_rank(self, cur: _CompatCursor, user_id: int) -> int:
        row = cur.execute(
            """
            SELECT 1 + COUNT(*) AS rank_val FROM users
            WHERE (level * 2000 + xp_current) > (
                SELECT (level * 2000 + xp_current) FROM users WHERE id = ?
            )
            """,
            (user_id,),
        ).fetchone()
        return int(row["rank_val"]) if row else 1

    def _friendship_status(self, cur: _CompatCursor, viewer_id: int | None, target_id: int) -> tuple[str, int | None]:
        if viewer_id is None or viewer_id == target_id:
            return ("self" if viewer_id == target_id else "none", None)
        row = cur.execute(
            """
            SELECT id, requester_id, addressee_id, status FROM friendships
            WHERE (requester_id = ? AND addressee_id = ?)
               OR (requester_id = ? AND addressee_id = ?)
            """,
            (viewer_id, target_id, target_id, viewer_id),
        ).fetchone()
        if not row:
            return ("none", None)
        if row["status"] == "accepted":
            return ("friends", row["id"])
        if row["status"] == "pending":
            if row["requester_id"] == viewer_id:
                return ("outgoing_pending", row["id"])
            return ("incoming_pending", row["id"])
        return ("none", None)

    def _serialize_user_profile(
        self,
        cur: _CompatCursor,
        user_row: Any,
        viewer_id: int | None = None,
    ) -> dict[str, Any]:
        uid = user_row["id"]
        badges = [
            r["badge_id"]
            for r in cur.execute("SELECT badge_id FROM user_badges WHERE user_id = ? ORDER BY unlocked_at ASC", (uid,)).fetchall()
        ]
        story = [
            r["quest_id"]
            for r in cur.execute("SELECT quest_id FROM story_progress WHERE user_id = ?", (uid,)).fetchall()
        ]
        groups = [
            r["group_id"]
            for r in cur.execute("SELECT group_id FROM group_members WHERE user_id = ?", (uid,)).fetchall()
        ]
        rank = self._compute_global_rank(cur, uid)
        friend_status, friend_req_id = self._friendship_status(cur, viewer_id, uid)
        return {
            "id": uid,
            "username": user_row["username"],
            "displayName": user_row["display_name"],
            "level": user_row["level"],
            "xpCurrent": user_row["xp_current"],
            "xpForNextLevel": user_row["xp_for_next_level"],
            "rating": user_row["rating"],
            "wins": user_row["wins"],
            "losses": user_row["losses"],
            "currentStreak": user_row["current_streak"],
            "globalRank": rank,
            "totalRepsCount": user_row["total_reps_count"],
            "pushupPersonalBest": user_row["pushup_personal_best"],
            "coins": user_row["coins"],
            "dailyWins": user_row["daily_wins"],
            "unlockedBadgeIds": badges,
            "completedStoryQuestIds": story,
            "joinedGroupIds": groups,
            "friendshipStatus": friend_status,
            "friendRequestId": friend_req_id,
        }

    def register_user(self, username: str, password: str) -> tuple[int, dict[str, Any]]:
        clean = username.strip()
        if len(clean) < 3:
            return (HTTPStatus.BAD_REQUEST, {"error": "Username must be at least 3 characters"})
        if len(password) < 4:
            return (HTTPStatus.BAD_REQUEST, {"error": "Password must be at least 4 characters"})

        with self._session(write=True) as cur:
            exists = cur.execute("SELECT id FROM users WHERE LOWER(username) = LOWER(?)", (clean,)).fetchone()
            if exists:
                return (HTTPStatus.CONFLICT, {"error": "Username already exists"})
            now = int(time.time())
            uid = cur.insert_and_get_id(
                """
                INSERT INTO users (
                    username, display_name, password_hash, level, xp_current, xp_for_next_level,
                    rating, wins, losses, current_streak, total_reps_count, pushup_personal_best,
                    coins, daily_wins, created_at
                ) VALUES (?, ?, ?, 1, 0, 2000, 1200, 0, 0, 0, 0, 0, 0, 0, ?)
                """,
                (clean, clean, hash_password(password), now),
            )
            token = secrets.token_urlsafe(32)
            cur.execute("INSERT INTO sessions (token, user_id, created_at) VALUES (?, ?, ?)", (token, uid, now))
            user_row = cur.execute("SELECT * FROM users WHERE id = ?", (uid,)).fetchone()
            return (HTTPStatus.CREATED, {"token": token, "user": self._serialize_user_profile(cur, user_row, uid)})

    def login_user(self, username: str, password: str) -> tuple[int, dict[str, Any]]:
        clean = username.strip()
        if not clean:
            return (HTTPStatus.BAD_REQUEST, {"error": "Username is required"})
        with self._session(write=True) as cur:
            row = cur.execute("SELECT * FROM users WHERE LOWER(username) = LOWER(?)", (clean,)).fetchone()
            if not row or not verify_password(password, row["password_hash"]):
                return (HTTPStatus.UNAUTHORIZED, {"error": "Invalid username or password"})
            token = secrets.token_urlsafe(32)
            cur.execute("INSERT INTO sessions (token, user_id, created_at) VALUES (?, ?, ?)", (token, row["id"], int(time.time())))
            return (HTTPStatus.OK, {"token": token, "user": self._serialize_user_profile(cur, row, row["id"])})

    def get_user_by_token(self, token: str | None) -> dict[str, Any] | None:
        if not token:
            return None
        with self._session() as cur:
            row = cur.execute(
                """
                SELECT u.* FROM sessions s
                JOIN users u ON u.id = s.user_id
                WHERE s.token = ?
                """,
                (token,),
            ).fetchone()
            return dict(row) if row is not None else None

    def get_me(self, user_id: int) -> dict[str, Any]:
        with self._session() as cur:
            row = cur.execute("SELECT * FROM users WHERE id = ?", (user_id,)).fetchone()
            return {"user": self._serialize_user_profile(cur, row, user_id)}

    def get_profile(self, username: str, viewer_id: int | None) -> tuple[int, dict[str, Any]]:
        with self._session() as cur:
            row = cur.execute("SELECT * FROM users WHERE LOWER(username) = LOWER(?)", (username.strip(),)).fetchone()
            if not row:
                return (HTTPStatus.NOT_FOUND, {"error": "Warrior not found"})
            return (HTTPStatus.OK, {"user": self._serialize_user_profile(cur, row, viewer_id)})

    def update_display_name(self, user_id: int, display_name: str) -> tuple[int, dict[str, Any]]:
        clean = display_name.strip()
        if len(clean) < 2:
            return (HTTPStatus.BAD_REQUEST, {"error": "Display name too short"})
        with self._session(write=True) as cur:
            cur.execute("UPDATE users SET display_name = ? WHERE id = ?", (clean, user_id))
            row = cur.execute("SELECT * FROM users WHERE id = ?", (user_id,)).fetchone()
            return (HTTPStatus.OK, {"user": self._serialize_user_profile(cur, row, user_id)})

    def search_users(self, query: str, viewer_id: int | None) -> list[dict[str, Any]]:
        q = query.strip()
        with self._session() as cur:
            if q:
                rows = cur.execute(
                    """
                    SELECT * FROM users
                    WHERE LOWER(username) LIKE LOWER(?) OR LOWER(display_name) LIKE LOWER(?)
                    ORDER BY level DESC, total_reps_count DESC
                    LIMIT 30
                    """,
                    (f"%{q}%", f"%{q}%"),
                ).fetchall()
            else:
                rows = cur.execute(
                    "SELECT * FROM users ORDER BY level DESC, total_reps_count DESC LIMIT 25"
                ).fetchall()
            results = []
            for r in rows:
                if viewer_id is not None and r["id"] == viewer_id:
                    continue
                badge_row = cur.execute(
                    "SELECT COUNT(*) AS cnt FROM user_badges WHERE user_id = ?",
                    (r["id"],),
                ).fetchone()
                badge_count = int(badge_row["cnt"]) if badge_row else 0
                status, req_id = self._friendship_status(cur, viewer_id, r["id"])
                results.append(
                    {
                        "id": str(r["id"]),
                        "username": r["username"],
                        "displayName": r["display_name"],
                        "level": r["level"],
                        "rating": r["rating"],
                        "wins": r["wins"],
                        "totalRepsCount": r["total_reps_count"],
                        "badgeCount": badge_count,
                        "isOnline": True,
                        "friendshipStatus": status,
                        "friendRequestId": req_id,
                    }
                )
            return results

    def get_friends_bundle(self, user_id: int) -> dict[str, Any]:
        with self._session() as cur:
            accepted_rows = cur.execute(
                """
                SELECT f.id AS req_id, u.* FROM friendships f
                JOIN users u ON u.id = CASE WHEN f.requester_id = ? THEN f.addressee_id ELSE f.requester_id END
                WHERE (f.requester_id = ? OR f.addressee_id = ?) AND f.status = 'accepted'
                ORDER BY u.level DESC
                """,
                (user_id, user_id, user_id),
            ).fetchall()

            incoming_rows = cur.execute(
                """
                SELECT f.id AS req_id, f.created_at, u.* FROM friendships f
                JOIN users u ON u.id = f.requester_id
                WHERE f.addressee_id = ? AND f.status = 'pending'
                ORDER BY f.created_at DESC
                """,
                (user_id,),
            ).fetchall()

            outgoing_rows = cur.execute(
                """
                SELECT f.id AS req_id, f.created_at, u.* FROM friendships f
                JOIN users u ON u.id = f.addressee_id
                WHERE f.requester_id = ? AND f.status = 'pending'
                ORDER BY f.created_at DESC
                """,
                (user_id,),
            ).fetchall()

            def pack(r: Any, status: str) -> dict[str, Any]:
                brow = cur.execute("SELECT COUNT(*) AS cnt FROM user_badges WHERE user_id = ?", (r["id"],)).fetchone()
                bcount = int(brow["cnt"]) if brow else 0
                return {
                    "id": str(r["id"]),
                    "requestId": r["req_id"],
                    "username": r["username"],
                    "displayName": r["display_name"],
                    "level": r["level"],
                    "rating": r["rating"],
                    "wins": r["wins"],
                    "totalRepsCount": r["total_reps_count"],
                    "badgeCount": bcount,
                    "isOnline": True,
                    "friendshipStatus": status,
                }

            return {
                "friends": [pack(r, "friends") for r in accepted_rows],
                "incomingRequests": [pack(r, "incoming_pending") for r in incoming_rows],
                "outgoingRequests": [pack(r, "outgoing_pending") for r in outgoing_rows],
            }

    def send_friend_request(self, requester_id: int, target_username: str) -> tuple[int, dict[str, Any]]:
        clean = target_username.strip()
        with self._session(write=True) as cur:
            target = cur.execute("SELECT * FROM users WHERE LOWER(username) = LOWER(?)", (clean,)).fetchone()
            if not target:
                return (HTTPStatus.NOT_FOUND, {"error": f"User '{clean}' not found"})
            if target["id"] == requester_id:
                return (HTTPStatus.BAD_REQUEST, {"error": "Cannot send friend request to yourself"})

            now = int(time.time())
            existing = cur.execute(
                """
                SELECT * FROM friendships
                WHERE (requester_id = ? AND addressee_id = ?)
                   OR (requester_id = ? AND addressee_id = ?)
                """,
                (requester_id, target["id"], target["id"], requester_id),
            ).fetchone()

            if existing:
                if existing["status"] == "accepted":
                    return (HTTPStatus.OK, {"status": "friends", "message": "Already friends"})
                if existing["status"] == "pending":
                    if existing["addressee_id"] == requester_id:
                        cur.execute("UPDATE friendships SET status = 'accepted' WHERE id = ?", (existing["id"],))
                        return (HTTPStatus.OK, {"status": "friends", "message": "Friend request accepted"})
                    return (HTTPStatus.OK, {"status": "outgoing_pending", "message": "Friend request already sent"})
                cur.execute(
                    "UPDATE friendships SET requester_id = ?, addressee_id = ?, status = 'pending', created_at = ? WHERE id = ?",
                    (requester_id, target["id"], now, existing["id"]),
                )
            else:
                cur.execute(
                    "INSERT INTO friendships (requester_id, addressee_id, status, created_at) VALUES (?, ?, 'pending', ?)",
                    (requester_id, target["id"], now),
                )

            return (HTTPStatus.CREATED, {"status": "outgoing_pending", "message": f"Friend request sent to {target['username']}"})

    def respond_friend_request(
        self,
        user_id: int,
        action: str,
        request_id: int | None = None,
        from_username: str | None = None,
    ) -> tuple[int, dict[str, Any]]:
        if action not in ("accept", "decline"):
            return (HTTPStatus.BAD_REQUEST, {"error": "Action must be 'accept' or 'decline'"})

        with self._session(write=True) as cur:
            row = None
            if request_id is not None:
                row = cur.execute(
                    "SELECT * FROM friendships WHERE id = ? AND addressee_id = ? AND status = 'pending'",
                    (request_id, user_id),
                ).fetchone()
            elif from_username:
                sender = cur.execute("SELECT id FROM users WHERE LOWER(username) = LOWER(?)", (from_username.strip(),)).fetchone()
                if sender:
                    row = cur.execute(
                        "SELECT * FROM friendships WHERE requester_id = ? AND addressee_id = ? AND status = 'pending'",
                        (sender["id"], user_id),
                    ).fetchone()

            if not row:
                return (HTTPStatus.NOT_FOUND, {"error": "Pending friend request not found"})

            next_status = "accepted" if action == "accept" else "declined"
            cur.execute("UPDATE friendships SET status = ? WHERE id = ?", (next_status, row["id"]))
            if next_status == "accepted":
                now = int(time.time())
                cur.execute(
                    "INSERT INTO user_badges (user_id, badge_id, unlocked_at) VALUES (?, 'social_ally', ?) ON CONFLICT (user_id, badge_id) DO NOTHING",
                    (user_id, now),
                )
                cur.execute(
                    "INSERT INTO user_badges (user_id, badge_id, unlocked_at) VALUES (?, 'social_ally', ?) ON CONFLICT (user_id, badge_id) DO NOTHING",
                    (row["requester_id"], now),
                )
            return (HTTPStatus.OK, {"status": "friends" if next_status == "accepted" else "declined"})

    def get_groups(self, user_id: int | None) -> list[dict[str, Any]]:
        with self._session() as cur:
            rows = cur.execute("SELECT * FROM groups ORDER BY created_at DESC, name ASC").fetchall()
            out = []
            for g in rows:
                cnt_row = cur.execute("SELECT COUNT(*) AS cnt FROM group_members WHERE group_id = ?", (g["id"],)).fetchone()
                cnt = int(cnt_row["cnt"]) if cnt_row else 0
                joined = False
                if user_id is not None:
                    joined = cur.execute(
                        "SELECT 1 FROM group_members WHERE group_id = ? AND user_id = ?",
                        (g["id"], user_id),
                    ).fetchone() is not None
                out.append(
                    {
                        "id": g["id"],
                        "name": g["name"],
                        "description": g["description"],
                        "memberCount": cnt,
                        "activeNow": max(1, cnt),
                        "joined": joined,
                    }
                )
            return out

    def create_group(self, user_row: dict[str, Any], name: str, description: str) -> tuple[int, dict[str, Any]]:
        clean_name = name.strip()
        clean_desc = description.strip() or "PushUp Slayer training squad"
        if user_row["total_reps_count"] < SQUAD_UNLOCK_PUSHUPS:
            return (
                HTTPStatus.FORBIDDEN,
                {
                    "error": (
                        f"Complete {SQUAD_UNLOCK_PUSHUPS:,} verified push-ups to create a squad "
                        f"(current: {user_row['total_reps_count']:,}/{SQUAD_UNLOCK_PUSHUPS:,})"
                    )
                },
            )
        if len(clean_name) < 3 or len(clean_name) > 40:
            return (HTTPStatus.BAD_REQUEST, {"error": "Squad name must be 3 to 40 characters"})

        with self._session(write=True) as cur:
            dup = cur.execute("SELECT id FROM groups WHERE LOWER(name) = LOWER(?)", (clean_name,)).fetchone()
            if dup:
                return (HTTPStatus.CONFLICT, {"error": f"Squad '{clean_name}' already exists"})
            group_id = slugify_squad_id(clean_name)
            now = int(time.time())
            cur.execute(
                "INSERT INTO groups (id, name, description, creator_id, active_now, created_at) VALUES (?, ?, ?, ?, 1, ?)",
                (group_id, clean_name, clean_desc, user_row["id"], now),
            )
            cur.execute(
                "INSERT INTO group_members (group_id, user_id, joined_at) VALUES (?, ?, ?) ON CONFLICT (group_id, user_id) DO NOTHING",
                (group_id, user_row["id"], now),
            )
            cur.execute(
                "INSERT INTO user_badges (user_id, badge_id, unlocked_at) VALUES (?, 'social_ally', ?) ON CONFLICT (user_id, badge_id) DO NOTHING",
                (user_row["id"], now),
            )
            return (
                HTTPStatus.CREATED,
                {
                    "group": {
                        "id": group_id,
                        "name": clean_name,
                        "description": clean_desc,
                        "memberCount": 1,
                        "activeNow": 1,
                        "joined": True,
                    }
                },
            )

    def toggle_group(self, user_id: int, group_id: str) -> tuple[int, dict[str, Any]]:
        with self._session(write=True) as cur:
            grp = cur.execute("SELECT id FROM groups WHERE id = ?", (group_id,)).fetchone()
            if not grp:
                return (HTTPStatus.NOT_FOUND, {"error": "Squad not found"})
            exists = cur.execute(
                "SELECT 1 FROM group_members WHERE group_id = ? AND user_id = ?",
                (group_id, user_id),
            ).fetchone()
            if exists:
                cur.execute("DELETE FROM group_members WHERE group_id = ? AND user_id = ?", (group_id, user_id))
                joined = False
            else:
                now = int(time.time())
                cur.execute(
                    "INSERT INTO group_members (group_id, user_id, joined_at) VALUES (?, ?, ?) ON CONFLICT (group_id, user_id) DO NOTHING",
                    (group_id, user_id, now),
                )
                cur.execute(
                    "INSERT INTO user_badges (user_id, badge_id, unlocked_at) VALUES (?, 'social_ally', ?) ON CONFLICT (user_id, badge_id) DO NOTHING",
                    (user_id, now),
                )
                joined = True
            return (HTTPStatus.OK, {"groupId": group_id, "joined": joined})

    def get_messages(self, channel_id: str, viewer_username: str | None) -> list[dict[str, Any]]:
        with self._session() as cur:
            rows = cur.execute(
                "SELECT * FROM messages WHERE channel_id = ? ORDER BY created_at ASC, id ASC LIMIT 100",
                (channel_id,),
            ).fetchall()
            out = []
            for r in rows:
                is_self = viewer_username is not None and r["sender_name"].lower() == viewer_username.lower()
                out.append(
                    {
                        "id": f"msg_{r['id']}",
                        "senderName": r["sender_name"],
                        "text": r["text"],
                        "timestampLabel": time.strftime("%I:%M %p", time.localtime(r["created_at"])).lstrip("0"),
                        "isSelf": is_self,
                    }
                )
            return out

    def post_message(self, user_row: dict[str, Any], channel_id: str, text: str) -> tuple[int, dict[str, Any]]:
        clean = text.strip()
        if not clean:
            return (HTTPStatus.BAD_REQUEST, {"error": "Message text cannot be empty"})
        with self._session(write=True) as cur:
            now = int(time.time())
            msg_id = cur.insert_and_get_id(
                "INSERT INTO messages (channel_id, sender_id, sender_name, text, created_at) VALUES (?, ?, ?, ?, ?)",
                (channel_id, user_row["id"], user_row["username"], clean, now),
            )
            return (
                HTTPStatus.CREATED,
                {
                    "message": {
                        "id": f"msg_{msg_id}",
                        "senderName": user_row["username"],
                        "text": clean,
                        "timestampLabel": time.strftime("%I:%M %p", time.localtime(now)).lstrip("0"),
                        "isSelf": True,
                    }
                },
            )

    def get_leaderboard(self, tab: str, viewer_id: int | None) -> list[dict[str, Any]]:
        tab_upper = tab.upper()
        with self._session() as cur:
            if tab_upper == "FRIENDS" and viewer_id is not None:
                rows = cur.execute(
                    """
                    SELECT * FROM users
                    WHERE id = ?
                       OR id IN (
                           SELECT CASE WHEN requester_id = ? THEN addressee_id ELSE requester_id END
                           FROM friendships
                           WHERE (requester_id = ? OR addressee_id = ?) AND status = 'accepted'
                       )
                    ORDER BY (level * 2000 + xp_current) DESC, total_reps_count DESC
                    LIMIT 30
                    """,
                    (viewer_id, viewer_id, viewer_id, viewer_id),
                ).fetchall()
            elif tab_upper == "WEEKLY":
                rows = cur.execute(
                    "SELECT * FROM users ORDER BY (total_reps_count + wins * 20) DESC LIMIT 30"
                ).fetchall()
            elif tab_upper == "MONTHLY":
                rows = cur.execute(
                    "SELECT * FROM users ORDER BY (wins * 250 + total_reps_count) DESC LIMIT 30"
                ).fetchall()
            else:
                rows = cur.execute(
                    "SELECT * FROM users ORDER BY (level * 2000 + xp_current) DESC, total_reps_count DESC LIMIT 30"
                ).fetchall()

            result = []
            for idx, r in enumerate(rows, start=1):
                xp_score = r["level"] * 2000 + r["xp_current"]
                if tab_upper == "WEEKLY":
                    xp_score = r["total_reps_count"] + r["wins"] * 20
                elif tab_upper == "MONTHLY":
                    xp_score = r["wins"] * 250 + r["total_reps_count"]
                brow = cur.execute("SELECT COUNT(*) AS cnt FROM user_badges WHERE user_id = ?", (r["id"],)).fetchone()
                badge_count = int(brow["cnt"]) if brow else 0
                result.append(
                    {
                        "rank": idx,
                        "username": r["username"],
                        "xpPoints": xp_score,
                        "rating": r["rating"],
                        "level": r["level"],
                        "badgeCount": badge_count,
                        "isCurrentUser": viewer_id is not None and r["id"] == viewer_id,
                    }
                )
            return result

    def complete_match(self, user_id: int, payload: dict[str, Any]) -> tuple[int, dict[str, Any]]:
        valid_reps = max(0, int(payload.get("validReps", 0)))
        bad_reps = max(0, int(payload.get("invalidAttempts", 0)))
        duration_sec = max(1, int(payload.get("durationSec", 60)))
        story_quest_id = payload.get("storyQuestId")
        sets_completed = max(1, int(payload.get("setsCompleted", 1)))
        voice_enabled = bool(payload.get("voiceCoachEnabled", True))

        with self._session(write=True) as cur:
            user = cur.execute("SELECT * FROM users WHERE id = ?", (user_id,)).fetchone()
            if not user:
                return (HTTPStatus.NOT_FOUND, {"error": "User not found"})

            now = int(time.time())
            existing_badges = {
                r["badge_id"]
                for r in cur.execute("SELECT badge_id FROM user_badges WHERE user_id = ?", (user_id,)).fetchall()
            }
            completed_story = {
                r["quest_id"]
                for r in cur.execute("SELECT quest_id FROM story_progress WHERE user_id = ?", (user_id,)).fetchall()
            }

            story_passed = False
            bonus_xp = 0
            bonus_coins = 0
            won = False

            if story_quest_id and story_quest_id in STORY_QUESTS:
                q = STORY_QUESTS[story_quest_id]
                within_bad = q["max_bad"] is None or bad_reps <= q["max_bad"]
                story_passed = (
                    sets_completed >= q["sets"]
                    and valid_reps >= q["sets"] * q["reps_per_set"]
                    and within_bad
                )
                won = story_passed
                already = story_quest_id in completed_story
                if story_passed:
                    bonus_xp = q["xp"] if not already else q["xp"] // 3
                    bonus_coins = q["coins"] if not already else q["coins"] // 3
                    completed_story.add(story_quest_id)
                    upsert_sql = (
                        """
                        INSERT INTO story_progress (user_id, quest_id, best_reps, completed_at)
                        VALUES (?, ?, ?, ?)
                        ON CONFLICT (user_id, quest_id) DO UPDATE SET best_reps = GREATEST(story_progress.best_reps, EXCLUDED.best_reps)
                        """
                        if self.is_postgres
                        else """
                        INSERT INTO story_progress (user_id, quest_id, best_reps, completed_at)
                        VALUES (?, ?, ?, ?)
                        ON CONFLICT(user_id, quest_id) DO UPDATE SET best_reps = MAX(story_progress.best_reps, excluded.best_reps)
                        """
                    )
                    cur.execute(upsert_sql, (user_id, story_quest_id, valid_reps, now))
            else:
                pace_target = max(10, duration_sec // 4)
                won = valid_reps >= pace_target and valid_reps > 0

            base_xp = max(50, valid_reps * 20) if valid_reps > 0 else 0
            base_coins = max(25, valid_reps * 8) if valid_reps > 0 else 0
            earned_xp = base_xp + bonus_xp
            earned_coins = base_coins + bonus_coins

            total_xp = user["xp_current"] + earned_xp
            next_level = user["level"] + (total_xp // user["xp_for_next_level"])
            rem_xp = total_xp % user["xp_for_next_level"]
            next_wins = user["wins"] + (1 if won else 0)
            next_losses = user["losses"] + (1 if (not story_quest_id and valid_reps > 0 and not won) else 0)
            next_reps = user["total_reps_count"] + valid_reps
            next_pb = max(user["pushup_personal_best"], valid_reps)
            next_coins = user["coins"] + earned_coins
            next_daily_wins = user["daily_wins"] + (1 if won else 0)
            next_streak = max(1, user["current_streak"]) if valid_reps > 0 else user["current_streak"]

            cur.execute(
                """
                UPDATE users
                SET level = ?, xp_current = ?, wins = ?, losses = ?, current_streak = ?,
                    total_reps_count = ?, pushup_personal_best = ?, coins = ?, daily_wins = ?
                WHERE id = ?
                """,
                (
                    next_level,
                    rem_xp,
                    next_wins,
                    next_losses,
                    next_streak,
                    next_reps,
                    next_pb,
                    next_coins,
                    next_daily_wins,
                    user_id,
                ),
            )

            fc_row = cur.execute(
                "SELECT COUNT(*) AS cnt FROM friendships WHERE (requester_id = ? OR addressee_id = ?) AND status = 'accepted'",
                (user_id, user_id),
            ).fetchone()
            friends_count = int(fc_row["cnt"]) if fc_row else 0
            gc_row = cur.execute(
                "SELECT COUNT(*) AS cnt FROM group_members WHERE user_id = ?",
                (user_id,),
            ).fetchone()
            groups_count = int(gc_row["cnt"]) if gc_row else 0

            updated_badges = evaluate_badges_for_user(
                total_reps=next_reps,
                personal_best=next_pb,
                wins=next_wins,
                streak=next_streak,
                completed_story=completed_story,
                friends_count=friends_count,
                groups_count=groups_count,
                match_valid_reps=valid_reps,
                match_bad_reps=bad_reps,
                match_duration_sec=duration_sec,
                match_sets=sets_completed,
                daily_wins=next_daily_wins,
                voice_enabled=voice_enabled,
                existing=existing_badges,
            )
            newly_unlocked = sorted(updated_badges - existing_badges)
            for bid in newly_unlocked:
                cur.execute(
                    "INSERT INTO user_badges (user_id, badge_id, unlocked_at) VALUES (?, ?, ?) ON CONFLICT (user_id, badge_id) DO NOTHING",
                    (user_id, bid, now),
                )

            cur.execute(
                """
                INSERT INTO match_history (
                    user_id, mode, exercise_name, duration_sec, valid_reps, invalid_attempts,
                    story_quest_id, xp_earned, coins_earned, won, created_at
                ) VALUES (?, ?, 'Push-Ups', ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    user_id,
                    "story" if story_quest_id else "battle",
                    duration_sec,
                    valid_reps,
                    bad_reps,
                    story_quest_id,
                    earned_xp,
                    earned_coins,
                    1 if won else 0,
                    now,
                ),
            )
            updated_row = cur.execute("SELECT * FROM users WHERE id = ?", (user_id,)).fetchone()
            return (
                HTTPStatus.OK,
                {
                    "user": self._serialize_user_profile(cur, updated_row, user_id),
                    "newlyUnlockedBadgeIds": newly_unlocked,
                    "earnedXp": earned_xp,
                    "earnedCoins": earned_coins,
                    "storyPassed": story_passed,
                },
            )

    def _serialize_live_match(self, cur: _CompatCursor, match_row: Any, viewer_id: int) -> dict[str, Any]:
        is_p1 = match_row["player1_id"] == viewer_id
        opp_id = match_row["player2_id"] if is_p1 else match_row["player1_id"]
        opp_row = cur.execute("SELECT username, display_name, level, rating FROM users WHERE id = ?", (opp_id,)).fetchone()
        opponent = (
            {
                "username": opp_row["username"],
                "displayName": opp_row["display_name"],
                "level": opp_row["level"],
                "rating": opp_row["rating"],
            }
            if opp_row
            else {"username": "Challenger", "displayName": "Challenger", "level": 1, "rating": 1200}
        )
        return {
            "matchId": match_row["id"],
            "durationSec": match_row["duration_sec"],
            "status": match_row["status"],
            "opponent": opponent,
            "myReps": match_row["player1_reps"] if is_p1 else match_row["player2_reps"],
            "opponentReps": match_row["player2_reps"] if is_p1 else match_row["player1_reps"],
            "opponentFinished": bool(match_row["player2_finished"] if is_p1 else match_row["player1_finished"]),
        }

    def join_matchmaking(self, user_id: int, duration_sec: int) -> tuple[int, dict[str, Any]]:
        dur = max(15, int(duration_sec or 60))
        now = int(time.time())
        with self._session(write=True) as cur:
            # Purge stale waiting entries (no heartbeat for > 90s)
            cur.execute("DELETE FROM matchmaking_queue WHERE status = 'waiting' AND last_seen_at < ?", (now - 90,))
            # Clear any previous queue row of caller before re-evaluating
            cur.execute("DELETE FROM matchmaking_queue WHERE user_id = ?", (user_id,))

            waiting_opp = cur.execute(
                """
                SELECT * FROM matchmaking_queue
                WHERE status = 'waiting' AND duration_sec = ? AND user_id != ?
                ORDER BY created_at ASC
                LIMIT 1
                """,
                (dur, user_id),
            ).fetchone()

            if waiting_opp:
                match_id = f"duel_{secrets.token_hex(6)}"
                opp_id = waiting_opp["user_id"]
                cur.execute(
                    """
                    INSERT INTO live_matches (
                        id, player1_id, player2_id, duration_sec,
                        player1_reps, player2_reps, player1_finished, player2_finished,
                        status, created_at, updated_at
                    ) VALUES (?, ?, ?, ?, 0, 0, 0, 0, 'active', ?, ?)
                    """,
                    (match_id, opp_id, user_id, dur, now, now),
                )
                cur.execute(
                    "UPDATE matchmaking_queue SET status = 'matched', match_id = ?, last_seen_at = ? WHERE user_id = ?",
                    (match_id, now, opp_id),
                )
                cur.execute(
                    """
                    INSERT INTO matchmaking_queue (user_id, duration_sec, status, match_id, last_seen_at, created_at)
                    VALUES (?, ?, 'matched', ?, ?, ?)
                    """,
                    (user_id, dur, match_id, now, now),
                )
                mrow = cur.execute("SELECT * FROM live_matches WHERE id = ?", (match_id,)).fetchone()
                return (HTTPStatus.OK, {"status": "matched", "match": self._serialize_live_match(cur, mrow, user_id)})

            cur.execute(
                """
                INSERT INTO matchmaking_queue (user_id, duration_sec, status, match_id, last_seen_at, created_at)
                VALUES (?, ?, 'waiting', NULL, ?, ?)
                """,
                (user_id, dur, now, now),
            )
            cnt_row = cur.execute(
                "SELECT COUNT(*) AS cnt FROM matchmaking_queue WHERE status = 'waiting' AND duration_sec = ?",
                (dur,),
            ).fetchone()
            waiting_count = int(cnt_row["cnt"]) if cnt_row else 1
            return (HTTPStatus.OK, {"status": "searching", "durationSec": dur, "waitingCount": waiting_count})

    def get_matchmaking_status(self, user_id: int) -> tuple[int, dict[str, Any]]:
        now = int(time.time())
        with self._session(write=True) as cur:
            cur.execute("DELETE FROM matchmaking_queue WHERE status = 'waiting' AND last_seen_at < ?", (now - 90,))
            row = cur.execute("SELECT * FROM matchmaking_queue WHERE user_id = ?", (user_id,)).fetchone()
            if not row:
                return (HTTPStatus.OK, {"status": "idle"})
            if row["status"] == "matched" and row["match_id"]:
                mrow = cur.execute("SELECT * FROM live_matches WHERE id = ?", (row["match_id"],)).fetchone()
                if mrow:
                    return (HTTPStatus.OK, {"status": "matched", "match": self._serialize_live_match(cur, mrow, user_id)})
                return (HTTPStatus.OK, {"status": "idle"})
            # Heartbeat so player can wait as long as they want until another joins or they quit
            cur.execute("UPDATE matchmaking_queue SET last_seen_at = ? WHERE user_id = ?", (now, user_id))
            cnt_row = cur.execute(
                "SELECT COUNT(*) AS cnt FROM matchmaking_queue WHERE status = 'waiting' AND duration_sec = ?",
                (row["duration_sec"],),
            ).fetchone()
            waiting_count = int(cnt_row["cnt"]) if cnt_row else 1
            return (
                HTTPStatus.OK,
                {"status": "searching", "durationSec": row["duration_sec"], "waitingCount": waiting_count},
            )

    def cancel_matchmaking(self, user_id: int) -> tuple[int, dict[str, Any]]:
        with self._session(write=True) as cur:
            cur.execute("DELETE FROM matchmaking_queue WHERE user_id = ?", (user_id,))
        return (HTTPStatus.OK, {"status": "cancelled"})

    def update_live_match_progress(
        self,
        user_id: int,
        match_id: str,
        reps: int,
        finished: bool,
    ) -> tuple[int, dict[str, Any]]:
        now = int(time.time())
        clean_reps = max(0, int(reps))
        with self._session(write=True) as cur:
            mrow = cur.execute("SELECT * FROM live_matches WHERE id = ?", (match_id,)).fetchone()
            if not mrow or (mrow["player1_id"] != user_id and mrow["player2_id"] != user_id):
                return (HTTPStatus.NOT_FOUND, {"error": "Live match not found"})
            is_p1 = mrow["player1_id"] == user_id
            if is_p1:
                p1_reps = max(mrow["player1_reps"], clean_reps)
                p1_fin = 1 if (mrow["player1_finished"] or finished) else 0
                p2_reps = mrow["player2_reps"]
                p2_fin = mrow["player2_finished"]
            else:
                p1_reps = mrow["player1_reps"]
                p1_fin = mrow["player1_finished"]
                p2_reps = max(mrow["player2_reps"], clean_reps)
                p2_fin = 1 if (mrow["player2_finished"] or finished) else 0
            next_status = "completed" if (p1_fin and p2_fin) else "active"
            cur.execute(
                """
                UPDATE live_matches
                SET player1_reps = ?, player2_reps = ?, player1_finished = ?, player2_finished = ?,
                    status = ?, updated_at = ?
                WHERE id = ?
                """,
                (p1_reps, p2_reps, p1_fin, p2_fin, next_status, now, match_id),
            )
            cur.execute("DELETE FROM matchmaking_queue WHERE user_id = ?", (user_id,))
            updated = cur.execute("SELECT * FROM live_matches WHERE id = ?", (match_id,)).fetchone()
            return (HTTPStatus.OK, {"match": self._serialize_live_match(cur, updated, user_id)})


class PushUpSlayerHandler(BaseHTTPRequestHandler):
    server_version = "PushUpSlayer/0.4"

    def _send_json(self, status: int, data: Any) -> None:
        raw = json.dumps(data).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(raw)))
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Headers", "Authorization, Content-Type")
        self.send_header("Access-Control-Allow-Methods", "GET, POST, PATCH, OPTIONS")
        self.end_headers()
        self.wfile.write(raw)

    def _read_json_body(self) -> dict[str, Any]:
        length = int(self.headers.get("Content-Length", "0") or 0)
        if length <= 0:
            return {}
        raw = self.rfile.read(length)
        return json.loads(raw.decode("utf-8"))

    def _current_user(self) -> dict[str, Any] | None:
        auth = self.headers.get("Authorization", "")
        if auth.lower().startswith("bearer "):
            token = auth[7:].strip()
            return self.server.db.get_user_by_token(token)  # type: ignore[attr-defined]
        return None

    def log_message(self, format: str, *args: Any) -> None:
        pass

    def do_OPTIONS(self) -> None:
        self._send_json(HTTPStatus.NO_CONTENT, {})

    def do_GET(self) -> None:
        db: BackendDatabase = self.server.db  # type: ignore[attr-defined]
        parsed = urlparse(self.path)
        path = parsed.path.rstrip("/") or "/"
        qs = parse_qs(parsed.query)
        viewer = self._current_user()
        viewer_id = viewer["id"] if viewer else None

        if path == "/" or path == "/health":
            keepalive = getattr(self.server, "keepalive", None)
            self._send_json(
                HTTPStatus.OK,
                {
                    "status": "ok",
                    "service": "pushup-slayer-backend",
                    "version": "0.4.0",
                    "database": "postgresql" if db.is_postgres else "sqlite",
                    "keepalive": keepalive.stats() if keepalive else None,
                },
            )
            return

        if path == "/keepalive":
            keepalive = getattr(self.server, "keepalive", None)
            pulse = db.run_keepalive_crud()
            self._send_json(
                HTTPStatus.OK,
                {
                    "status": "ok",
                    "service": "pushup-slayer-backend",
                    "database": "postgresql" if db.is_postgres else "sqlite",
                    "dbPulse": pulse,
                    "keepalive": keepalive.stats() if keepalive else None,
                },
            )
            return

        if path == "/users/me":
            if not viewer:
                self._send_json(HTTPStatus.UNAUTHORIZED, {"error": "Authentication required"})
                return
            self._send_json(HTTPStatus.OK, db.get_me(viewer["id"]))
            return

        if path == "/users/search":
            query = qs.get("q", [""])[0]
            self._send_json(HTTPStatus.OK, {"users": db.search_users(query, viewer_id)})
            return

        if path.startswith("/users/"):
            username = unquote(path[len("/users/"):])
            status, payload = db.get_profile(username, viewer_id)
            self._send_json(status, payload)
            return

        if path == "/friends":
            if not viewer:
                self._send_json(HTTPStatus.UNAUTHORIZED, {"error": "Authentication required"})
                return
            self._send_json(HTTPStatus.OK, db.get_friends_bundle(viewer["id"]))
            return

        if path == "/groups":
            self._send_json(HTTPStatus.OK, {"groups": db.get_groups(viewer_id)})
            return

        if path.startswith("/chats/") and path.endswith("/messages"):
            channel_id = unquote(path[len("/chats/"):-len("/messages")])
            viewer_name = viewer["username"] if viewer else None
            self._send_json(HTTPStatus.OK, {"messages": db.get_messages(channel_id, viewer_name)})
            return

        if path == "/leaderboard":
            tab = qs.get("tab", ["GLOBAL"])[0]
            self._send_json(HTTPStatus.OK, {"rows": db.get_leaderboard(tab, viewer_id)})
            return

        if path == "/matchmaking/status":
            if not viewer:
                self._send_json(HTTPStatus.UNAUTHORIZED, {"error": "Authentication required"})
                return
            status, payload = db.get_matchmaking_status(viewer["id"])
            self._send_json(status, payload)
            return

        self._send_json(HTTPStatus.NOT_FOUND, {"error": f"Unknown route: {path}"})

    def do_POST(self) -> None:
        db: BackendDatabase = self.server.db  # type: ignore[attr-defined]
        parsed = urlparse(self.path)
        path = parsed.path.rstrip("/")
        try:
            body = self._read_json_body()
        except Exception:
            self._send_json(HTTPStatus.BAD_REQUEST, {"error": "Invalid JSON body"})
            return

        if path == "/auth/register":
            status, payload = db.register_user(body.get("username", ""), body.get("password", ""))
            self._send_json(status, payload)
            return

        if path == "/auth/login":
            status, payload = db.login_user(body.get("username", ""), body.get("password", ""))
            self._send_json(status, payload)
            return

        viewer = self._current_user()
        if not viewer:
            self._send_json(HTTPStatus.UNAUTHORIZED, {"error": "Authentication required"})
            return

        if path == "/friends/request":
            status, payload = db.send_friend_request(viewer["id"], body.get("targetUsername", ""))
            self._send_json(status, payload)
            return

        if path == "/friends/respond":
            req_id = body.get("requestId")
            status, payload = db.respond_friend_request(
                user_id=viewer["id"],
                action=body.get("action", ""),
                request_id=int(req_id) if req_id is not None else None,
                from_username=body.get("fromUsername"),
            )
            self._send_json(status, payload)
            return

        if path == "/groups":
            status, payload = db.create_group(
                user_row=viewer,
                name=body.get("name", ""),
                description=body.get("description", ""),
            )
            self._send_json(status, payload)
            return

        if path.startswith("/groups/") and path.endswith("/toggle"):
            group_id = unquote(path[len("/groups/"):-len("/toggle")])
            status, payload = db.toggle_group(viewer["id"], group_id)
            self._send_json(status, payload)
            return

        if path.startswith("/chats/") and path.endswith("/messages"):
            channel_id = unquote(path[len("/chats/"):-len("/messages")])
            status, payload = db.post_message(viewer, channel_id, body.get("text", ""))
            self._send_json(status, payload)
            return

        if path == "/matches/complete":
            status, payload = db.complete_match(viewer["id"], body)
            self._send_json(status, payload)
            return

        if path == "/matchmaking/join":
            status, payload = db.join_matchmaking(viewer["id"], int(body.get("durationSec", 60)))
            self._send_json(status, payload)
            return

        if path == "/matchmaking/cancel":
            status, payload = db.cancel_matchmaking(viewer["id"])
            self._send_json(status, payload)
            return

        if path.startswith("/matches/live/") and path.endswith("/progress"):
            match_id = unquote(path[len("/matches/live/"):-len("/progress")])
            status, payload = db.update_live_match_progress(
                viewer["id"],
                match_id,
                int(body.get("reps", 0)),
                bool(body.get("finished", False)),
            )
            self._send_json(status, payload)
            return

        self._send_json(HTTPStatus.NOT_FOUND, {"error": f"Unknown route: {path}"})

    def do_PATCH(self) -> None:
        db: BackendDatabase = self.server.db  # type: ignore[attr-defined]
        path = urlparse(self.path).path.rstrip("/")
        viewer = self._current_user()
        if not viewer:
            self._send_json(HTTPStatus.UNAUTHORIZED, {"error": "Authentication required"})
            return
        try:
            body = self._read_json_body()
        except Exception:
            self._send_json(HTTPStatus.BAD_REQUEST, {"error": "Invalid JSON body"})
            return

        if path == "/users/me":
            status, payload = db.update_display_name(viewer["id"], body.get("displayName", ""))
            self._send_json(status, payload)
            return

        self._send_json(HTTPStatus.NOT_FOUND, {"error": f"Unknown route: {path}"})


class KeepAliveWorker:
    """Periodically runs a DB CRUD pulse (insert/read/delete) and pings the Render URL."""

    def __init__(
        self,
        db: BackendDatabase,
        self_ping_url: str = DEFAULT_SELF_PING_URL,
        interval_sec: int = DEFAULT_KEEPALIVE_INTERVAL_SEC,
    ) -> None:
        self.db = db
        self.self_ping_url = self_ping_url.strip()
        self.interval_sec = max(30, int(interval_sec))
        self._stop_event = threading.Event()
        self._thread: threading.Thread | None = None
        self._lock = threading.Lock()
        self._runs = 0
        self._last_db_pulse: dict[str, Any] | None = None
        self._last_http_status: int | None = None
        self._last_error: str | None = None

    def start(self) -> None:
        if self._thread is not None and self._thread.is_alive():
            return
        self._stop_event.clear()
        self._thread = threading.Thread(target=self._loop, name="keepalive-worker", daemon=True)
        self._thread.start()

    def stop(self) -> None:
        self._stop_event.set()
        if self._thread is not None and self._thread.is_alive():
            self._thread.join(timeout=2.0)

    def run_once(self) -> dict[str, Any]:
        db_pulse: dict[str, Any] | None = None
        http_status: int | None = None
        err_msg: str | None = None

        try:
            db_pulse = self.db.run_keepalive_crud()
        except Exception as exc:
            err_msg = f"db_pulse: {exc}"

        if self.self_ping_url:
            try:
                req = url_request.Request(
                    self.self_ping_url,
                    headers={"User-Agent": "PushUpSlayer-KeepAlive/1.0"},
                    method="GET",
                )
                with url_request.urlopen(req, timeout=20) as resp:
                    http_status = int(resp.status)
            except url_error.HTTPError as exc:
                http_status = int(exc.code)
            except Exception as exc:
                err_msg = f"{err_msg}; http_ping: {exc}" if err_msg else f"http_ping: {exc}"

        with self._lock:
            self._runs += 1
            self._last_db_pulse = db_pulse
            self._last_http_status = http_status
            self._last_error = err_msg

        return {
            "runs": self._runs,
            "dbPulse": db_pulse,
            "httpStatus": http_status,
            "error": err_msg,
        }

    def stats(self) -> dict[str, Any]:
        with self._lock:
            return {
                "enabled": self._thread is not None and self._thread.is_alive(),
                "intervalSec": self.interval_sec,
                "selfPingUrl": self.self_ping_url or None,
                "runs": self._runs,
                "lastHttpStatus": self._last_http_status,
                "lastDbPulse": self._last_db_pulse,
                "lastError": self._last_error,
            }

    def _loop(self) -> None:
        while not self._stop_event.wait(self.interval_sec):
            self.run_once()


def create_server(
    host: str = DEFAULT_HOST,
    port: int = DEFAULT_PORT,
    db_path: str = DEFAULT_DB_PATH,
    database_url: str = DEFAULT_DATABASE_URL,
    enable_keepalive: bool = False,
    keepalive_interval_sec: int = DEFAULT_KEEPALIVE_INTERVAL_SEC,
    self_ping_url: str = DEFAULT_SELF_PING_URL,
) -> ThreadingHTTPServer:
    server = ThreadingHTTPServer((host, port), PushUpSlayerHandler)
    db = BackendDatabase(db_path=db_path, database_url=database_url)
    keepalive = KeepAliveWorker(
        db=db,
        self_ping_url=self_ping_url,
        interval_sec=keepalive_interval_sec,
    )
    server.db = db  # type: ignore[attr-defined]
    server.keepalive = keepalive  # type: ignore[attr-defined]
    if enable_keepalive:
        keepalive.start()
    return server


if __name__ == "__main__":
    srv = create_server(enable_keepalive=DEFAULT_KEEPALIVE_ENABLED)
    db_info = "postgresql (Aiven/DATABASE_URL)" if srv.db.is_postgres else f"sqlite ({DEFAULT_DB_PATH})"  # type: ignore[attr-defined]
    ka_info = f"every {DEFAULT_KEEPALIVE_INTERVAL_SEC}s" if DEFAULT_KEEPALIVE_ENABLED else "disabled"
    print(
        f"PushUp Slayer backend listening on http://{DEFAULT_HOST}:{DEFAULT_PORT} "
        f"(db={db_info}, keepalive={ka_info}, ping={DEFAULT_SELF_PING_URL or 'db-only'})"
    )
    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        print("\nShutting down PushUp Slayer backend...")
        srv.keepalive.stop()  # type: ignore[attr-defined]
        srv.shutdown()
        srv.db.close()  # type: ignore[attr-defined]
