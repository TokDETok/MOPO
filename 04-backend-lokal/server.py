#!/usr/bin/env python3
"""
MOPO Local Backend Server (100% Python 3 Standard Library)
Stores all user accounts, per-account settings, and eating habits locally inside:
  04-backend-lokal/data/mopo_backend.db
  04-backend-lokal/data/accounts/<username>.json  (ZERO secrets/hashes/tokens)

Zero third-party packages, zero cloud/Firebase, zero paid services.
"""

from __future__ import annotations

import argparse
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
import uuid
from collections import Counter
from http import HTTPStatus
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from typing import Any, Optional
from urllib.parse import urlparse

SCHEMA_VERSION = 2
PBKDF2_ITERATIONS = 120_000
PBKDF2_DKLEN = 32
SALT_BYTES = 16
SESSION_TTL_MS = 30 * 24 * 60 * 60 * 1000  # 30 days
MAX_BODY_BYTES = 65_536  # 64 KB
MAX_AVG_MEAL_SPEND_IDR = 50_000_000
MAX_HABIT_COUNT = 1_000_000
CATEGORY_ORDER = ("SOUPY", "FRIED", "BOILED", "GRILLED", "OTHER")

USERNAME_RE = re.compile(r"^[a-z0-9_.]{3,30}$")
EMAIL_RE = re.compile(r"^[^@\s]+@[^@\s]+\.[^@\s]+$")
RESERVED_USERNAMES = {"local_default", "admin", "root", "system", "null", "undefined"}
ALLOWED_LANGUAGES = {"id", "en"}
ALLOWED_THEMES = {"light", "dark", "system"}
ALLOWED_AREAS = {
    "ALL_DIY",
    "UGM_POGUNG",
    "GEJAYAN",
    "JAKAL",
    "SETURAN",
    "UMY_KASIHAN",
    "CONDONGCATUR",
    "MALIOBORO_KOTA",
}
ALLOWED_CATEGORIES = {"SOUPY", "FRIED", "BOILED", "GRILLED", "OTHER"}
ALLOWED_EVENT_TYPES = {"SOLO_DECISION", "GROUP_DECISION", "EXPENSE_LOGGED", "FAVORITE_ADDED"}
ALLOWED_MEAL_SLOTS = {"BREAKFAST", "LUNCH", "SNACK", "DINNER", "LATE_NIGHT"}


def now_ms() -> int:
    return int(time.time() * 1000)


def is_strict_int(value: Any) -> bool:
    return isinstance(value, int) and not isinstance(value, bool)


def hash_password(password: str, salt_hex: Optional[str] = None) -> tuple[str, str]:
    salt_bytes = bytes.fromhex(salt_hex) if salt_hex else secrets.token_bytes(SALT_BYTES)
    dk = hashlib.pbkdf2_hmac(
        "sha256",
        password.encode("utf-8"),
        salt_bytes,
        PBKDF2_ITERATIONS,
        dklen=PBKDF2_DKLEN,
    )
    return dk.hex(), salt_bytes.hex()


def verify_password(password: str, stored_hash: str, stored_salt: str) -> bool:
    if not stored_hash or not stored_salt:
        return False
    try:
        computed, _ = hash_password(password, stored_salt)
        return hmac.compare_digest(computed, stored_hash)
    except ValueError:
        return False


def hash_token(raw_token: str) -> str:
    return hashlib.sha256(raw_token.encode("utf-8")).hexdigest()


def infer_meal_slot(epoch_ms: int) -> str:
    # Convert epoch millis to local WIB (+07:00) hour for consistent Yogyakarta meal slot
    wib_sec = (epoch_ms // 1000) + 7 * 3600
    hour = (wib_sec // 3600) % 24
    if 5 <= hour <= 10:
        return "BREAKFAST"
    if 11 <= hour <= 14:
        return "LUNCH"
    if 15 <= hour <= 17:
        return "SNACK"
    if 18 <= hour <= 21:
        return "DINNER"
    return "LATE_NIGHT"


class ValidationError(Exception):
    def __init__(self, code: str, message_id: str, message_en: str, status: int = 400):
        super().__init__(message_en)
        self.code = code
        self.message_id = message_id
        self.message_en = message_en
        self.status = status


def validate_username(raw: Any) -> str:
    if not isinstance(raw, str):
        raise ValidationError(
            "VALIDATION_ERROR",
            "Username wajib diisi.",
            "Username is required.",
        )
    u = raw.strip().lower()
    if not USERNAME_RE.match(u) or ".." in u or u in RESERVED_USERNAMES:
        raise ValidationError(
            "VALIDATION_ERROR",
            "Username harus 3–30 karakter (huruf kecil, angka, titik, atau underscore).",
            "Username must be 3–30 characters (lowercase letters, digits, dot, or underscore).",
        )
    return u


def validate_password(raw: Any) -> str:
    if not isinstance(raw, str) or len(raw) < 6 or len(raw) > 72 or not raw.strip():
        raise ValidationError(
            "VALIDATION_ERROR",
            "Kata sandi harus terdiri dari 6–72 karakter dan tidak boleh hanya spasi.",
            "Password must be 6–72 characters and cannot be blank.",
        )
    return raw


def validate_display_name(raw: Any, fallback: Optional[str] = None) -> str:
    if raw is None and fallback is not None:
        return fallback
    if not isinstance(raw, str):
        raise ValidationError(
            "VALIDATION_ERROR",
            "Nama panggilan harus berupa teks (1–30 karakter).",
            "Display name must be text (1–30 characters).",
        )
    name = raw.strip()
    if not name and fallback is not None:
        return fallback
    if not (1 <= len(name) <= 30):
        raise ValidationError(
            "VALIDATION_ERROR",
            "Nama panggilan harus 1–30 karakter.",
            "Display name must be 1–30 characters.",
        )
    return name


def validate_email(raw: Any) -> Optional[str]:
    if raw is None:
        return None
    if not isinstance(raw, str):
        raise ValidationError("VALIDATION_ERROR", "Format email tidak valid.", "Invalid email format.")
    em = raw.strip().lower()
    if not em:
        return None
    if len(em) > 100 or not EMAIL_RE.match(em):
        raise ValidationError("VALIDATION_ERROR", "Format email tidak valid.", "Invalid email format.")
    return em


def validate_settings_patch(patch: dict[str, Any], current: dict[str, Any]) -> dict[str, Any]:
    lang = patch.get("languageCode", current["languageCode"])
    theme = patch.get("themeMode", current["themeMode"])
    area = patch.get("defaultArea", current["defaultArea"])
    daily = patch.get("dailyBudgetIdr", current["dailyBudgetIdr"])
    monthly = patch.get("monthlyBudgetIdr", current["monthlyBudgetIdr"])
    use_gps = patch.get("useGps", current["useGps"])
    onboarding = patch.get("onboardingCompleted", current["onboardingCompleted"])
    updated_at = patch.get("updatedAt", now_ms())

    if lang not in ALLOWED_LANGUAGES:
        raise ValidationError("VALIDATION_ERROR", "Pilihan bahasa harus 'id' atau 'en'.", "Language must be 'id' or 'en'.")
    if theme not in ALLOWED_THEMES:
        raise ValidationError("VALIDATION_ERROR", "Tema harus 'light', 'dark', atau 'system'.", "Theme must be 'light', 'dark', or 'system'.")
    if area not in ALLOWED_AREAS:
        raise ValidationError("VALIDATION_ERROR", "Area DIY tidak dikenali.", "Unknown Yogyakarta area.")
    if not is_strict_int(daily) or not (5_000 <= daily <= 50_000_000):
        raise ValidationError(
            "VALIDATION_ERROR",
            "Bujet harian harus bilangan bulat Rupiah antara Rp 5.000 dan Rp 50.000.000.",
            "Daily budget must be a whole Rupiah integer between Rp 5,000 and Rp 50,000,000.",
        )
    if not is_strict_int(monthly) or not (daily <= monthly <= 500_000_000):
        raise ValidationError(
            "VALIDATION_ERROR",
            "Bujet bulanan harus bilangan bulat Rupiah minimal sebesar bujet harian (maks. Rp 500.000.000).",
            "Monthly budget must be a whole Rupiah integer at least equal to daily budget (max Rp 500,000,000).",
        )
    if not isinstance(use_gps, bool):
        raise ValidationError("VALIDATION_ERROR", "useGps harus boolean.", "useGps must be boolean.")
    if not isinstance(onboarding, bool):
        raise ValidationError("VALIDATION_ERROR", "onboardingCompleted harus boolean.", "onboardingCompleted must be boolean.")
    if not is_strict_int(updated_at) or updated_at <= 0:
        updated_at = now_ms()

    return {
        "languageCode": lang,
        "themeMode": theme,
        "defaultArea": area,
        "dailyBudgetIdr": daily,
        "monthlyBudgetIdr": monthly,
        "useGps": use_gps,
        "onboardingCompleted": onboarding,
        "updatedAt": updated_at,
    }


def validate_habit_event(raw: Any) -> dict[str, Any]:
    if not isinstance(raw, dict):
        raise ValidationError("VALIDATION_ERROR", "Format event kebiasaan tidak valid.", "Invalid habit event object.")
    event_type = raw.get("eventType")
    if event_type not in ALLOWED_EVENT_TYPES:
        raise ValidationError("VALIDATION_ERROR", "Jenis event kebiasaan tidak valid.", "Invalid habit eventType.")
    client_event_id = raw.get("clientEventId")
    if client_event_id is not None:
        if not isinstance(client_event_id, str) or not (1 <= len(client_event_id.strip()) <= 80):
            raise ValidationError("VALIDATION_ERROR", "clientEventId tidak valid.", "Invalid clientEventId.")
        client_event_id = client_event_id.strip()

    category = raw.get("category")
    if category is not None and category != "":
        if category not in ALLOWED_CATEGORIES:
            raise ValidationError("VALIDATION_ERROR", "Kategori makanan tidak valid.", "Invalid food category.")
    else:
        category = None

    area = raw.get("area")
    if area is not None and area != "":
        if area not in ALLOWED_AREAS or area == "ALL_DIY":
            area = None
    else:
        area = None

    restaurant_id = raw.get("restaurantId")
    if restaurant_id is not None:
        restaurant_id = str(restaurant_id).strip()[:80] or None

    restaurant_name = raw.get("restaurantName")
    if restaurant_name is not None:
        restaurant_name = str(restaurant_name).strip()[:100] or None

    amount_idr = raw.get("amountIdr")
    if event_type == "EXPENSE_LOGGED":
        if not is_strict_int(amount_idr) or not (1 <= amount_idr <= 50_000_000):
            raise ValidationError(
                "VALIDATION_ERROR",
                "Nominal pengeluaran harus bilangan bulat Rupiah antara Rp 1 dan Rp 50.000.000.",
                "Expense amount must be a whole Rupiah integer between Rp 1 and Rp 50,000,000.",
            )
    elif amount_idr is not None:
        if not is_strict_int(amount_idr) or not (0 <= amount_idr <= 50_000_000):
            raise ValidationError("VALIDATION_ERROR", "Nominal Rupiah tidak valid.", "Invalid Rupiah integer.")

    occurred_at = raw.get("occurredAt", now_ms())
    if not is_strict_int(occurred_at) or occurred_at <= 0:
        occurred_at = now_ms()

    meal_slot = raw.get("mealSlot")
    if meal_slot is not None and meal_slot != "":
        if meal_slot not in ALLOWED_MEAL_SLOTS:
            raise ValidationError("VALIDATION_ERROR", "Slot jam makan tidak valid.", "Invalid mealSlot.")
    else:
        meal_slot = infer_meal_slot(occurred_at)

    return {
        "clientEventId": client_event_id,
        "eventType": event_type,
        "category": category,
        "area": area,
        "restaurantId": restaurant_id,
        "restaurantName": restaurant_name,
        "amountIdr": amount_idr,
        "mealSlot": meal_slot,
        "occurredAt": occurred_at,
    }


def validate_habits_snapshot(raw: Any) -> dict[str, Any]:
    if not isinstance(raw, dict):
        raise ValidationError(
            "VALIDATION_ERROR",
            "Format ringkasan kebiasaan (habits) harus berupa objek JSON.",
            "Habits snapshot must be a JSON object.",
        )

    c_upd = raw.get("updatedAt")
    if c_upd is None:
        c_upd = 0
    if not is_strict_int(c_upd) or c_upd < 0:
        raise ValidationError(
            "VALIDATION_ERROR",
            "updatedAt pada habits harus berupa bilangan bulat >= 0.",
            "habits.updatedAt must be a non-negative integer.",
        )

    def _validate_count(field_name: str, label_id: str) -> int:
        val = raw.get(field_name)
        if val is None:
            return 0
        if not is_strict_int(val) or not (0 <= val <= MAX_HABIT_COUNT):
            raise ValidationError(
                "VALIDATION_ERROR",
                f"{label_id} harus bilangan bulat antara 0 dan {MAX_HABIT_COUNT}.",
                f"habits.{field_name} must be an integer between 0 and {MAX_HABIT_COUNT}.",
            )
        return val

    c_solo = _validate_count("totalSoloDecisions", "Total keputusan solo")
    c_group = _validate_count("totalGroupDecisions", "Total keputusan grup")
    c_exp = _validate_count("totalExpensesCount", "Total catatan pengeluaran")

    c_avg = raw.get("avgMealSpendIdr")
    if c_avg is None:
        c_avg = 0
    if not is_strict_int(c_avg) or not (0 <= c_avg <= MAX_AVG_MEAL_SPEND_IDR):
        raise ValidationError(
            "VALIDATION_ERROR",
            "Rata-rata pengeluaran makan harus bilangan bulat Rupiah antara Rp 0 dan Rp 50.000.000.",
            "habits.avgMealSpendIdr must be a whole Rupiah integer between Rp 0 and Rp 50,000,000.",
        )

    raw_counts = raw.get("categoryCounts")
    if raw_counts is None:
        clean_counts = {c: 0 for c in CATEGORY_ORDER}
    else:
        if not isinstance(raw_counts, dict):
            raise ValidationError(
                "VALIDATION_ERROR",
                "habits.categoryCounts harus berupa objek JSON jumlah per kategori.",
                "habits.categoryCounts must be a JSON object mapping categories to integer counts.",
            )
        for cat_key, cat_val in raw_counts.items():
            if not isinstance(cat_key, str) or cat_key not in ALLOWED_CATEGORIES:
                raise ValidationError(
                    "VALIDATION_ERROR",
                    f"Kategori '{cat_key}' pada categoryCounts tidak dikenali.",
                    f"Unknown category '{cat_key}' in habits.categoryCounts.",
                )
            if not is_strict_int(cat_val) or not (0 <= cat_val <= MAX_HABIT_COUNT):
                raise ValidationError(
                    "VALIDATION_ERROR",
                    f"Jumlah kategori '{cat_key}' harus bilangan bulat antara 0 dan {MAX_HABIT_COUNT}.",
                    f"Category count for '{cat_key}' must be an integer between 0 and {MAX_HABIT_COUNT}.",
                )
        clean_counts = {c: raw_counts.get(c, 0) for c in CATEGORY_ORDER}

    top_cat = raw.get("topCategory")
    if top_cat not in ALLOWED_CATEGORIES:
        top_cat = None

    fav_area = raw.get("favoriteArea")
    if fav_area not in ALLOWED_AREAS or fav_area == "ALL_DIY":
        fav_area = None

    peak_slot = raw.get("peakMealSlot")
    if peak_slot not in ALLOWED_MEAL_SLOTS:
        peak_slot = None

    raw_rid = raw.get("topRestaurantId")
    if raw_rid is None:
        top_rid = None
    elif isinstance(raw_rid, str):
        top_rid = raw_rid.strip()[:80] or None
    else:
        raise ValidationError(
            "VALIDATION_ERROR",
            "topRestaurantId harus berupa teks atau null.",
            "habits.topRestaurantId must be a string or null.",
        )

    raw_rname = raw.get("topRestaurantName")
    if raw_rname is None:
        top_rname = None
    elif isinstance(raw_rname, str):
        top_rname = raw_rname.strip()[:100] or None
    else:
        raise ValidationError(
            "VALIDATION_ERROR",
            "topRestaurantName harus berupa teks atau null.",
            "habits.topRestaurantName must be a string or null.",
        )

    return {
        "topCategory": top_cat,
        "favoriteArea": fav_area,
        "avgMealSpendIdr": c_avg,
        "totalSoloDecisions": c_solo,
        "totalGroupDecisions": c_group,
        "totalExpensesCount": c_exp,
        "peakMealSlot": peak_slot,
        "categoryCounts": clean_counts,
        "topRestaurantId": top_rid,
        "topRestaurantName": top_rname,
        "updatedAt": c_upd,
    }


class MopoLocalStore:
    """Thread-safe SQLite + atomic JSON per-account mirror storage inside 04-backend-lokal/data/."""

    def __init__(self, data_dir: Path):
        self.data_dir = data_dir.resolve()
        self.accounts_dir = self.data_dir / "accounts"
        self.db_path = self.data_dir / "mopo_backend.db"
        self.data_dir.mkdir(parents=True, exist_ok=True)
        self.accounts_dir.mkdir(parents=True, exist_ok=True)
        self._lock = threading.RLock()
        self._init_db()

    @contextmanager
    def _connect(self):
        conn = sqlite3.connect(str(self.db_path), timeout=10.0)
        conn.row_factory = sqlite3.Row
        try:
            conn.execute("PRAGMA foreign_keys = ON;")
            conn.execute("PRAGMA journal_mode = WAL;")
            yield conn
            conn.commit()
        except Exception:
            conn.rollback()
            raise
        finally:
            conn.close()

    def _init_db(self) -> None:
        with self._lock, self._connect() as conn:
            conn.executescript(
                """
                CREATE TABLE IF NOT EXISTS accounts (
                    account_id    TEXT PRIMARY KEY,
                    username      TEXT NOT NULL UNIQUE,
                    email         TEXT,
                    display_name  TEXT NOT NULL,
                    password_hash TEXT NOT NULL,
                    password_salt TEXT NOT NULL,
                    created_at    INTEGER NOT NULL,
                    last_login_at INTEGER NOT NULL
                );

                CREATE TABLE IF NOT EXISTS sessions (
                    token_hash    TEXT PRIMARY KEY,
                    account_id    TEXT NOT NULL,
                    device_label  TEXT NOT NULL DEFAULT 'android',
                    created_at    INTEGER NOT NULL,
                    expires_at    INTEGER NOT NULL,
                    revoked_at    INTEGER,
                    FOREIGN KEY (account_id) REFERENCES accounts(account_id) ON DELETE CASCADE
                );
                CREATE INDEX IF NOT EXISTS idx_sessions_account ON sessions(account_id);

                CREATE TABLE IF NOT EXISTS account_settings (
                    account_id           TEXT PRIMARY KEY,
                    language_code        TEXT NOT NULL DEFAULT 'id',
                    theme_mode           TEXT NOT NULL DEFAULT 'light',
                    default_area         TEXT NOT NULL DEFAULT 'ALL_DIY',
                    daily_budget_idr     INTEGER NOT NULL DEFAULT 50000,
                    monthly_budget_idr   INTEGER NOT NULL DEFAULT 1500000,
                    use_gps              INTEGER NOT NULL DEFAULT 1,
                    onboarding_completed INTEGER NOT NULL DEFAULT 0,
                    updated_at           INTEGER NOT NULL,
                    FOREIGN KEY (account_id) REFERENCES accounts(account_id) ON DELETE CASCADE
                );

                CREATE TABLE IF NOT EXISTS user_habits (
                    account_id            TEXT PRIMARY KEY,
                    top_category          TEXT,
                    favorite_area         TEXT,
                    avg_meal_spend_idr    INTEGER NOT NULL DEFAULT 0,
                    total_solo_decisions  INTEGER NOT NULL DEFAULT 0,
                    total_group_decisions INTEGER NOT NULL DEFAULT 0,
                    total_expenses_count  INTEGER NOT NULL DEFAULT 0,
                    peak_meal_slot        TEXT,
                    category_counts_json  TEXT NOT NULL DEFAULT '{}',
                    top_restaurant_id     TEXT,
                    top_restaurant_name   TEXT,
                    updated_at            INTEGER NOT NULL,
                    FOREIGN KEY (account_id) REFERENCES accounts(account_id) ON DELETE CASCADE
                );

                CREATE TABLE IF NOT EXISTS habit_events (
                    id              INTEGER PRIMARY KEY AUTOINCREMENT,
                    account_id      TEXT NOT NULL,
                    client_event_id TEXT,
                    event_type      TEXT NOT NULL,
                    category        TEXT,
                    area            TEXT,
                    restaurant_id   TEXT,
                    restaurant_name TEXT,
                    amount_idr      INTEGER,
                    meal_slot       TEXT,
                    occurred_at     INTEGER NOT NULL,
                    FOREIGN KEY (account_id) REFERENCES accounts(account_id) ON DELETE CASCADE
                );
                CREATE INDEX IF NOT EXISTS idx_habit_events_account_time
                    ON habit_events(account_id, occurred_at);
                CREATE UNIQUE INDEX IF NOT EXISTS idx_habit_events_idempotent
                    ON habit_events(account_id, client_event_id)
                    WHERE client_event_id IS NOT NULL;
                """
            )

    @staticmethod
    def _row_to_account(row: sqlite3.Row) -> dict[str, Any]:
        # NEVER includes password_hash or password_salt
        return {
            "accountId": row["account_id"],
            "username": row["username"],
            "email": row["email"],
            "displayName": row["display_name"],
            "createdAt": row["created_at"],
            "lastLoginAt": row["last_login_at"],
        }

    @staticmethod
    def _row_to_settings(row: sqlite3.Row) -> dict[str, Any]:
        return {
            "languageCode": row["language_code"],
            "themeMode": row["theme_mode"],
            "defaultArea": row["default_area"],
            "dailyBudgetIdr": row["daily_budget_idr"],
            "monthlyBudgetIdr": row["monthly_budget_idr"],
            "useGps": bool(row["use_gps"]),
            "onboardingCompleted": bool(row["onboarding_completed"]),
            "updatedAt": row["updated_at"],
        }

    @staticmethod
    def _row_to_habits(row: sqlite3.Row) -> dict[str, Any]:
        try:
            counts = json.loads(row["category_counts_json"] or "{}")
            if not isinstance(counts, dict):
                counts = {}
        except json.JSONDecodeError:
            counts = {}
        return {
            "topCategory": row["top_category"],
            "favoriteArea": row["favorite_area"],
            "avgMealSpendIdr": row["avg_meal_spend_idr"],
            "totalSoloDecisions": row["total_solo_decisions"],
            "totalGroupDecisions": row["total_group_decisions"],
            "totalExpensesCount": row["total_expenses_count"],
            "peakMealSlot": row["peak_meal_slot"],
            "categoryCounts": counts,
            "topRestaurantId": row["top_restaurant_id"],
            "topRestaurantName": row["top_restaurant_name"],
            "updatedAt": row["updated_at"],
        }

    @staticmethod
    def _row_to_event(row: sqlite3.Row) -> dict[str, Any]:
        return {
            "clientEventId": row["client_event_id"],
            "eventType": row["event_type"],
            "category": row["category"],
            "area": row["area"],
            "restaurantId": row["restaurant_id"],
            "restaurantName": row["restaurant_name"],
            "amountIdr": row["amount_idr"],
            "mealSlot": row["meal_slot"],
            "occurredAt": row["occurred_at"],
        }

    def _safe_account_json_path(self, username: str) -> Path:
        if not USERNAME_RE.match(username) or ".." in username:
            raise ValidationError("VALIDATION_ERROR", "Username tidak aman.", "Unsafe username.")
        target = (self.accounts_dir / f"{username}.json").resolve()
        if target.parent != self.accounts_dir.resolve():
            raise ValidationError("VALIDATION_ERROR", "Path file akun tidak valid.", "Invalid account file path.")
        return target

    def _write_account_mirror(self, conn: sqlite3.Connection, account_id: str) -> None:
        acc_row = conn.execute("SELECT * FROM accounts WHERE account_id = ?", (account_id,)).fetchone()
        set_row = conn.execute("SELECT * FROM account_settings WHERE account_id = ?", (account_id,)).fetchone()
        hab_row = conn.execute("SELECT * FROM user_habits WHERE account_id = ?", (account_id,)).fetchone()
        if not acc_row or not set_row or not hab_row:
            return
        ev_rows = conn.execute(
            "SELECT * FROM habit_events WHERE account_id = ? ORDER BY occurred_at DESC, id DESC LIMIT 20",
            (account_id,),
        ).fetchall()

        payload = {
            "schemaVersion": SCHEMA_VERSION,
            "account": self._row_to_account(acc_row),
            "settings": self._row_to_settings(set_row),
            "habits": self._row_to_habits(hab_row),
            "recentEvents": [self._row_to_event(r) for r in ev_rows],
        }
        target = self._safe_account_json_path(acc_row["username"])
        tmp = target.with_suffix(".json.tmp")
        tmp.write_text(json.dumps(payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        os.replace(tmp, target)

    def _create_session(self, conn: sqlite3.Connection, account_id: str, device_label: str) -> tuple[str, int]:
        raw_token = secrets.token_urlsafe(32)
        ts = now_ms()
        exp = ts + SESSION_TTL_MS
        conn.execute(
            """
            INSERT INTO sessions(token_hash, account_id, device_label, created_at, expires_at, revoked_at)
            VALUES (?, ?, ?, ?, ?, NULL)
            """,
            (hash_token(raw_token), account_id, (device_label or "android")[:40], ts, exp),
        )
        return raw_token, exp

    def _recalculate_habits_from_events(self, conn: sqlite3.Connection, account_id: str) -> dict[str, Any]:
        rows = conn.execute(
            "SELECT * FROM habit_events WHERE account_id = ? ORDER BY occurred_at ASC, id ASC",
            (account_id,),
        ).fetchall()

        cat_counts: Counter[str] = Counter()
        area_counts: Counter[str] = Counter()
        slot_counts: Counter[str] = Counter()
        rest_counts: Counter[str] = Counter()
        rest_names: dict[str, str] = {}

        solo_count = 0
        group_count = 0
        expense_count = 0
        expense_sum = 0

        for r in rows:
            et = r["event_type"]
            if et == "SOLO_DECISION":
                solo_count += 1
            elif et == "GROUP_DECISION":
                group_count += 1
            elif et == "EXPENSE_LOGGED":
                expense_count += 1
                if is_strict_int(r["amount_idr"]) and r["amount_idr"] > 0:
                    expense_sum += r["amount_idr"]

            if r["category"] in ALLOWED_CATEGORIES:
                cat_counts[r["category"]] += 1
            if r["area"] and r["area"] in ALLOWED_AREAS and r["area"] != "ALL_DIY":
                area_counts[r["area"]] += 1
            if r["meal_slot"] in ALLOWED_MEAL_SLOTS:
                slot_counts[r["meal_slot"]] += 1
            if r["restaurant_id"]:
                rest_counts[r["restaurant_id"]] += 1
                if r["restaurant_name"]:
                    rest_names[r["restaurant_id"]] = r["restaurant_name"]

        top_cat = cat_counts.most_common(1)[0][0] if cat_counts else None
        fav_area = area_counts.most_common(1)[0][0] if area_counts else None
        peak_slot = slot_counts.most_common(1)[0][0] if slot_counts else None
        top_rest_id = rest_counts.most_common(1)[0][0] if rest_counts else None
        top_rest_name = rest_names.get(top_rest_id) if top_rest_id else None
        avg_spend = (expense_sum // expense_count) if expense_count > 0 else 0

        full_counts = {c: cat_counts.get(c, 0) for c in ("SOUPY", "FRIED", "BOILED", "GRILLED", "OTHER")}
        ts = now_ms()
        conn.execute(
            """
            UPDATE user_habits
            SET top_category = ?, favorite_area = ?, avg_meal_spend_idr = ?,
                total_solo_decisions = ?, total_group_decisions = ?, total_expenses_count = ?,
                peak_meal_slot = ?, category_counts_json = ?,
                top_restaurant_id = ?, top_restaurant_name = ?, updated_at = ?
            WHERE account_id = ?
            """,
            (
                top_cat,
                fav_area,
                avg_spend,
                solo_count,
                group_count,
                expense_count,
                peak_slot,
                json.dumps(full_counts, separators=(",", ":")),
                top_rest_id,
                top_rest_name,
                ts,
                account_id,
            ),
        )
        hab_row = conn.execute("SELECT * FROM user_habits WHERE account_id = ?", (account_id,)).fetchone()
        return self._row_to_habits(hab_row)

    def authenticate(self, raw_token: str) -> str:
        if not raw_token:
            raise ValidationError("UNAUTHORIZED", "Sesi tidak ditemukan. Silakan masuk kembali.", "Session required. Please sign in.", 401)
        th = hash_token(raw_token)
        ts = now_ms()
        with self._lock, self._connect() as conn:
            row = conn.execute(
                "SELECT account_id, expires_at, revoked_at FROM sessions WHERE token_hash = ?",
                (th,),
            ).fetchone()
            if not row or row["revoked_at"] is not None or row["expires_at"] < ts:
                raise ValidationError("UNAUTHORIZED", "Sesi tidak valid atau sudah berakhir.", "Invalid or expired session.", 401)
            return row["account_id"]

    def register(self, body: dict[str, Any]) -> dict[str, Any]:
        username = validate_username(body.get("username"))
        password = validate_password(body.get("password"))
        display_name = validate_display_name(body.get("displayName"), fallback=username)
        email = validate_email(body.get("email"))
        device_label = str(body.get("deviceLabel") or "android")[:40]
        ts = now_ms()

        default_settings = {
            "languageCode": "id",
            "themeMode": "light",
            "defaultArea": "ALL_DIY",
            "dailyBudgetIdr": 50_000,
            "monthlyBudgetIdr": 1_500_000,
            "useGps": True,
            "onboardingCompleted": False,
            "updatedAt": ts,
        }
        init_patch = body.get("initialSettings")
        if init_patch is not None:
            if not isinstance(init_patch, dict):
                raise ValidationError("VALIDATION_ERROR", "initialSettings tidak valid.", "Invalid initialSettings.")
            settings = validate_settings_patch(init_patch, default_settings)
        else:
            settings = default_settings

        pw_hash, pw_salt = hash_password(password)
        account_id = "acc_" + uuid.uuid4().hex[:16]

        with self._lock, self._connect() as conn:
            existing = conn.execute("SELECT 1 FROM accounts WHERE username = ?", (username,)).fetchone()
            if existing:
                raise ValidationError(
                    "USERNAME_TAKEN",
                    "Username sudah digunakan. Pilih username lain.",
                    "Username is already taken. Please choose another.",
                    409,
                )

            conn.execute(
                """
                INSERT INTO accounts(account_id, username, email, display_name, password_hash, password_salt, created_at, last_login_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (account_id, username, email, display_name, pw_hash, pw_salt, ts, ts),
            )
            conn.execute(
                """
                INSERT INTO account_settings(account_id, language_code, theme_mode, default_area, daily_budget_idr, monthly_budget_idr, use_gps, onboarding_completed, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    account_id,
                    settings["languageCode"],
                    settings["themeMode"],
                    settings["defaultArea"],
                    settings["dailyBudgetIdr"],
                    settings["monthlyBudgetIdr"],
                    1 if settings["useGps"] else 0,
                    1 if settings["onboardingCompleted"] else 0,
                    settings["updatedAt"],
                ),
            )
            conn.execute(
                """
                INSERT INTO user_habits(account_id, top_category, favorite_area, avg_meal_spend_idr, total_solo_decisions, total_group_decisions, total_expenses_count, peak_meal_slot, category_counts_json, top_restaurant_id, top_restaurant_name, updated_at)
                VALUES (?, NULL, NULL, 0, 0, 0, 0, NULL, '{"SOUPY":0,"FRIED":0,"BOILED":0,"GRILLED":0,"OTHER":0}', NULL, NULL, ?)
                """,
                (account_id, ts),
            )
            token, expires_at = self._create_session(conn, account_id, device_label)
            self._write_account_mirror(conn, account_id)

            acc = self._row_to_account(conn.execute("SELECT * FROM accounts WHERE account_id = ?", (account_id,)).fetchone())
            stg = self._row_to_settings(conn.execute("SELECT * FROM account_settings WHERE account_id = ?", (account_id,)).fetchone())
            hab = self._row_to_habits(conn.execute("SELECT * FROM user_habits WHERE account_id = ?", (account_id,)).fetchone())
            return {
                "token": token,
                "expiresAt": expires_at,
                "account": acc,
                "settings": stg,
                "habits": hab,
            }

    def login(self, body: dict[str, Any]) -> dict[str, Any]:
        raw_user = body.get("username")
        raw_pass = body.get("password")
        if not isinstance(raw_user, str) or not raw_user.strip() or not isinstance(raw_pass, str) or not raw_pass:
            raise ValidationError(
                "VALIDATION_ERROR",
                "Username dan kata sandi wajib diisi.",
                "Username and password are required.",
            )
        username = raw_user.strip().lower()
        device_label = str(body.get("deviceLabel") or "android")[:40]

        with self._lock, self._connect() as conn:
            row = conn.execute("SELECT * FROM accounts WHERE username = ?", (username,)).fetchone()
            if not row or not verify_password(raw_pass, row["password_hash"], row["password_salt"]):
                raise ValidationError(
                    "INVALID_CREDENTIALS",
                    "Username atau kata sandi salah.",
                    "Invalid username or password.",
                    401,
                )
            account_id = row["account_id"]
            ts = now_ms()
            conn.execute("UPDATE accounts SET last_login_at = ? WHERE account_id = ?", (ts, account_id))
            token, expires_at = self._create_session(conn, account_id, device_label)
            self._write_account_mirror(conn, account_id)

            acc = self._row_to_account(conn.execute("SELECT * FROM accounts WHERE account_id = ?", (account_id,)).fetchone())
            stg = self._row_to_settings(conn.execute("SELECT * FROM account_settings WHERE account_id = ?", (account_id,)).fetchone())
            hab = self._row_to_habits(conn.execute("SELECT * FROM user_habits WHERE account_id = ?", (account_id,)).fetchone())
            return {
                "token": token,
                "expiresAt": expires_at,
                "account": acc,
                "settings": stg,
                "habits": hab,
            }

    def logout(self, raw_token: str) -> dict[str, Any]:
        account_id = self.authenticate(raw_token)
        th = hash_token(raw_token)
        with self._lock, self._connect() as conn:
            conn.execute(
                "UPDATE sessions SET revoked_at = ? WHERE token_hash = ? AND account_id = ?",
                (now_ms(), th, account_id),
            )
        return {"loggedOut": True}

    def get_me(self, account_id: str) -> dict[str, Any]:
        with self._lock, self._connect() as conn:
            acc = conn.execute("SELECT * FROM accounts WHERE account_id = ?", (account_id,)).fetchone()
            stg = conn.execute("SELECT * FROM account_settings WHERE account_id = ?", (account_id,)).fetchone()
            hab = conn.execute("SELECT * FROM user_habits WHERE account_id = ?", (account_id,)).fetchone()
            if not acc or not stg or not hab:
                raise ValidationError("UNAUTHORIZED", "Akun tidak ditemukan.", "Account not found.", 401)
            return {
                "account": self._row_to_account(acc),
                "settings": self._row_to_settings(stg),
                "habits": self._row_to_habits(hab),
            }

    def update_settings(self, account_id: str, body: dict[str, Any]) -> dict[str, Any]:
        with self._lock, self._connect() as conn:
            acc_row = conn.execute("SELECT * FROM accounts WHERE account_id = ?", (account_id,)).fetchone()
            stg_row = conn.execute("SELECT * FROM account_settings WHERE account_id = ?", (account_id,)).fetchone()
            if not acc_row or not stg_row:
                raise ValidationError("UNAUTHORIZED", "Akun tidak ditemukan.", "Account not found.", 401)

            if "displayName" in body and body["displayName"] is not None:
                new_name = validate_display_name(body["displayName"])
                conn.execute("UPDATE accounts SET display_name = ? WHERE account_id = ?", (new_name, account_id))

            current = self._row_to_settings(stg_row)
            merged = validate_settings_patch(body, current)
            conn.execute(
                """
                UPDATE account_settings
                SET language_code = ?, theme_mode = ?, default_area = ?,
                    daily_budget_idr = ?, monthly_budget_idr = ?,
                    use_gps = ?, onboarding_completed = ?, updated_at = ?
                WHERE account_id = ?
                """,
                (
                    merged["languageCode"],
                    merged["themeMode"],
                    merged["defaultArea"],
                    merged["dailyBudgetIdr"],
                    merged["monthlyBudgetIdr"],
                    1 if merged["useGps"] else 0,
                    1 if merged["onboardingCompleted"] else 0,
                    merged["updatedAt"],
                    account_id,
                ),
            )
            self._write_account_mirror(conn, account_id)
            acc = self._row_to_account(conn.execute("SELECT * FROM accounts WHERE account_id = ?", (account_id,)).fetchone())
            stg = self._row_to_settings(conn.execute("SELECT * FROM account_settings WHERE account_id = ?", (account_id,)).fetchone())
            return {"account": acc, "settings": stg}

    def get_habits(self, account_id: str) -> dict[str, Any]:
        with self._lock, self._connect() as conn:
            hab_row = conn.execute("SELECT * FROM user_habits WHERE account_id = ?", (account_id,)).fetchone()
            if not hab_row:
                raise ValidationError("UNAUTHORIZED", "Akun tidak ditemukan.", "Account not found.", 401)
            ev_rows = conn.execute(
                "SELECT * FROM habit_events WHERE account_id = ? ORDER BY occurred_at DESC, id DESC LIMIT 20",
                (account_id,),
            ).fetchall()
            return {
                "habits": self._row_to_habits(hab_row),
                "recentEvents": [self._row_to_event(r) for r in ev_rows],
            }

    def record_habit_event(self, account_id: str, body: dict[str, Any]) -> tuple[dict[str, Any], int]:
        ev = validate_habit_event(body)
        with self._lock, self._connect() as conn:
            dedup = False
            if ev["clientEventId"]:
                existing = conn.execute(
                    "SELECT 1 FROM habit_events WHERE account_id = ? AND client_event_id = ?",
                    (account_id, ev["clientEventId"]),
                ).fetchone()
                if existing:
                    dedup = True

            if not dedup:
                conn.execute(
                    """
                    INSERT INTO habit_events(account_id, client_event_id, event_type, category, area, restaurant_id, restaurant_name, amount_idr, meal_slot, occurred_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    (
                        account_id,
                        ev["clientEventId"],
                        ev["eventType"],
                        ev["category"],
                        ev["area"],
                        ev["restaurantId"],
                        ev["restaurantName"],
                        ev["amountIdr"],
                        ev["mealSlot"],
                        ev["occurredAt"],
                    ),
                )
                habits = self._recalculate_habits_from_events(conn, account_id)
                self._write_account_mirror(conn, account_id)
                return {"deduplicated": False, "habits": habits}, 201
            else:
                hab_row = conn.execute("SELECT * FROM user_habits WHERE account_id = ?", (account_id,)).fetchone()
                return {"deduplicated": True, "habits": self._row_to_habits(hab_row)}, 200

    def sync_account(self, account_id: str, body: dict[str, Any]) -> dict[str, Any]:
        with self._lock, self._connect() as conn:
            acc_row = conn.execute("SELECT * FROM accounts WHERE account_id = ?", (account_id,)).fetchone()
            stg_row = conn.execute("SELECT * FROM account_settings WHERE account_id = ?", (account_id,)).fetchone()
            hab_row = conn.execute("SELECT * FROM user_habits WHERE account_id = ?", (account_id,)).fetchone()
            if not acc_row or not stg_row or not hab_row:
                raise ValidationError("UNAUTHORIZED", "Akun tidak ditemukan.", "Account not found.", 401)

            # Validate entire sync payload strictly BEFORE mutating SQLite or JSON mirror
            new_display_name: Optional[str] = None
            if "displayName" in body and body["displayName"] is not None:
                new_display_name = validate_display_name(body["displayName"])

            current_settings = self._row_to_settings(stg_row)
            validated_settings: Optional[dict[str, Any]] = None
            raw_settings = body.get("settings")
            if raw_settings is not None:
                if not isinstance(raw_settings, dict):
                    raise ValidationError(
                        "VALIDATION_ERROR",
                        "Format pengaturan (settings) harus berupa objek JSON.",
                        "settings must be a JSON object.",
                    )
                validated_settings = validate_settings_patch(raw_settings, current_settings)

            validated_events: list[dict[str, Any]] = []
            raw_pending = body.get("pendingEvents")
            if raw_pending is not None:
                if not isinstance(raw_pending, list):
                    raise ValidationError(
                        "VALIDATION_ERROR",
                        "pendingEvents harus berupa array JSON.",
                        "pendingEvents must be a JSON array.",
                    )
                validated_events = [validate_habit_event(raw_ev) for raw_ev in raw_pending[:100]]

            validated_habits: Optional[dict[str, Any]] = None
            raw_habits = body.get("habits")
            if raw_habits is not None:
                validated_habits = validate_habits_snapshot(raw_habits)

            if new_display_name is not None:
                conn.execute("UPDATE accounts SET display_name = ? WHERE account_id = ?", (new_display_name, account_id))

            # 1. Settings Last-Write-Wins
            if validated_settings is not None and validated_settings["updatedAt"] >= current_settings["updatedAt"]:
                conn.execute(
                    """
                    UPDATE account_settings
                    SET language_code = ?, theme_mode = ?, default_area = ?,
                        daily_budget_idr = ?, monthly_budget_idr = ?,
                        use_gps = ?, onboarding_completed = ?, updated_at = ?
                    WHERE account_id = ?
                    """,
                    (
                        validated_settings["languageCode"],
                        validated_settings["themeMode"],
                        validated_settings["defaultArea"],
                        validated_settings["dailyBudgetIdr"],
                        validated_settings["monthlyBudgetIdr"],
                        1 if validated_settings["useGps"] else 0,
                        1 if validated_settings["onboardingCompleted"] else 0,
                        validated_settings["updatedAt"],
                        account_id,
                    ),
                )

            # 2. Pending Events (idempotent) + Habits merge
            inserted_any = False
            if validated_events:
                for ev in validated_events:
                    if ev["clientEventId"]:
                        ex = conn.execute(
                            "SELECT 1 FROM habit_events WHERE account_id = ? AND client_event_id = ?",
                            (account_id, ev["clientEventId"]),
                        ).fetchone()
                        if ex:
                            continue
                    conn.execute(
                        """
                        INSERT INTO habit_events(account_id, client_event_id, event_type, category, area, restaurant_id, restaurant_name, amount_idr, meal_slot, occurred_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                        (
                            account_id,
                            ev["clientEventId"],
                            ev["eventType"],
                            ev["category"],
                            ev["area"],
                            ev["restaurantId"],
                            ev["restaurantName"],
                            ev["amountIdr"],
                            ev["mealSlot"],
                            ev["occurredAt"],
                        ),
                    )
                    inserted_any = True
                self._recalculate_habits_from_events(conn, account_id)
            elif validated_habits is not None:
                server_habits = self._row_to_habits(hab_row)
                c_total = (
                    validated_habits["totalSoloDecisions"]
                    + validated_habits["totalGroupDecisions"]
                    + validated_habits["totalExpensesCount"]
                )
                s_total = (
                    server_habits["totalSoloDecisions"]
                    + server_habits["totalGroupDecisions"]
                    + server_habits["totalExpensesCount"]
                )
                if validated_habits["updatedAt"] > server_habits["updatedAt"] and c_total >= s_total:
                    conn.execute(
                        """
                        UPDATE user_habits
                        SET top_category = ?, favorite_area = ?, avg_meal_spend_idr = ?,
                            total_solo_decisions = ?, total_group_decisions = ?, total_expenses_count = ?,
                            peak_meal_slot = ?, category_counts_json = ?,
                            top_restaurant_id = ?, top_restaurant_name = ?, updated_at = ?
                        WHERE account_id = ?
                        """,
                        (
                            validated_habits["topCategory"],
                            validated_habits["favoriteArea"],
                            validated_habits["avgMealSpendIdr"],
                            validated_habits["totalSoloDecisions"],
                            validated_habits["totalGroupDecisions"],
                            validated_habits["totalExpensesCount"],
                            validated_habits["peakMealSlot"],
                            json.dumps(validated_habits["categoryCounts"], separators=(",", ":")),
                            validated_habits["topRestaurantId"],
                            validated_habits["topRestaurantName"],
                            validated_habits["updatedAt"],
                            account_id,
                        ),
                    )

            self._write_account_mirror(conn, account_id)
            acc = self._row_to_account(conn.execute("SELECT * FROM accounts WHERE account_id = ?", (account_id,)).fetchone())
            stg = self._row_to_settings(conn.execute("SELECT * FROM account_settings WHERE account_id = ?", (account_id,)).fetchone())
            hab = self._row_to_habits(conn.execute("SELECT * FROM user_habits WHERE account_id = ?", (account_id,)).fetchone())
            return {
                "account": acc,
                "settings": stg,
                "habits": hab,
                "eventsInserted": inserted_any,
                "syncedAt": now_ms(),
            }


def is_allowed_cors_origin(origin: Optional[str]) -> Optional[str]:
    if not origin:
        return None
    if origin == "null":
        return "null"
    parsed = urlparse(origin)
    if parsed.scheme in ("http", "https") and parsed.hostname in ("127.0.0.1", "localhost"):
        return origin
    return None


def make_handler(store: MopoLocalStore, quiet: bool = False):
    class MopoRequestHandler(BaseHTTPRequestHandler):
        server_version = "MopoLocalBackend/2.0"

        def log_message(self, format: str, *args: Any) -> None:
            if not quiet:
                # Safe request log: method, path, status ONLY (never headers/body/tokens)
                super().log_message(format, *args)

        def _send_cors_headers(self) -> None:
            origin = self.headers.get("Origin")
            allowed = is_allowed_cors_origin(origin)
            if allowed:
                self.send_header("Access-Control-Allow-Origin", allowed)
                self.send_header("Vary", "Origin")
            self.send_header("Access-Control-Allow-Methods", "GET, POST, PUT, OPTIONS")
            self.send_header("Access-Control-Allow-Headers", "Content-Type, Authorization")
            self.send_header("Access-Control-Max-Age", "3600")

        def _send_json(self, status: int, payload: dict[str, Any]) -> None:
            encoded = json.dumps(payload, ensure_ascii=False).encode("utf-8")
            self.send_response(status)
            self._send_cors_headers()
            self.send_header("Content-Type", "application/json; charset=utf-8")
            self.send_header("Content-Length", str(len(encoded)))
            self.send_header("Cache-Control", "no-store")
            self.end_headers()
            self.wfile.write(encoded)

        def _send_ok(self, data: dict[str, Any], status: int = 200) -> None:
            self._send_json(status, {"ok": True, "data": data})

        def _send_error_json(self, code: str, msg_id: str, msg_en: str, status: int) -> None:
            self._send_json(
                status,
                {"ok": False, "error": {"code": code, "messageId": msg_id, "messageEn": msg_en}},
            )

        def _read_json_body(self) -> dict[str, Any]:
            raw_len = self.headers.get("Content-Length", "0")
            try:
                length = int(raw_len)
            except ValueError:
                raise ValidationError("VALIDATION_ERROR", "Header Content-Length tidak valid.", "Invalid Content-Length header.")
            if length < 0:
                raise ValidationError("VALIDATION_ERROR", "Content-Length tidak valid.", "Invalid Content-Length.")
            if length > MAX_BODY_BYTES:
                raise ValidationError(
                    "PAYLOAD_TOO_LARGE",
                    "Ukuran payload melebihi batas maksimal 64 KB.",
                    "Payload exceeds 64 KB limit.",
                    413,
                )
            if length == 0:
                return {}
            raw = self.rfile.read(length)
            try:
                data = json.loads(raw.decode("utf-8"))
            except (UnicodeDecodeError, json.JSONDecodeError):
                raise ValidationError("VALIDATION_ERROR", "Body JSON tidak valid.", "Invalid JSON body.")
            if not isinstance(data, dict):
                raise ValidationError("VALIDATION_ERROR", "Body harus berupa objek JSON.", "Body must be a JSON object.")
            return data

        def _extract_bearer(self) -> str:
            auth = self.headers.get("Authorization", "")
            if auth.startswith("Bearer "):
                return auth[7:].strip()
            return ""

        def do_OPTIONS(self) -> None:
            self.send_response(HTTPStatus.NO_CONTENT)
            self._send_cors_headers()
            self.end_headers()

        def do_GET(self) -> None:
            path = urlparse(self.path).path.rstrip("/") or "/"
            try:
                if path == "/api/health":
                    self._send_ok(
                        {
                            "service": "mopo-local-backend",
                            "status": "healthy",
                            "schemaVersion": SCHEMA_VERSION,
                            "storage": "04-backend-lokal/data/mopo_backend.db",
                            "serverTime": now_ms(),
                        }
                    )
                    return
                if path == "/api/account/me":
                    acc_id = store.authenticate(self._extract_bearer())
                    self._send_ok(store.get_me(acc_id))
                    return
                if path == "/api/account/habits":
                    acc_id = store.authenticate(self._extract_bearer())
                    self._send_ok(store.get_habits(acc_id))
                    return
                self._send_error_json("NOT_FOUND", "Endpoint tidak ditemukan.", "Endpoint not found.", 404)
            except ValidationError as ve:
                self._send_error_json(ve.code, ve.message_id, ve.message_en, ve.status)
            except Exception:
                self._send_error_json("INTERNAL_ERROR", "Kesalahan internal server lokal.", "Internal local server error.", 500)

        def do_POST(self) -> None:
            path = urlparse(self.path).path.rstrip("/") or "/"
            try:
                if path == "/api/auth/register":
                    body = self._read_json_body()
                    self._send_ok(store.register(body), status=201)
                    return
                if path == "/api/auth/login":
                    body = self._read_json_body()
                    self._send_ok(store.login(body), status=200)
                    return
                if path == "/api/auth/logout":
                    _ = self._read_json_body()
                    self._send_ok(store.logout(self._extract_bearer()), status=200)
                    return
                if path == "/api/account/habits/event":
                    acc_id = store.authenticate(self._extract_bearer())
                    body = self._read_json_body()
                    res, st = store.record_habit_event(acc_id, body)
                    self._send_ok(res, status=st)
                    return
                self._send_error_json("NOT_FOUND", "Endpoint tidak ditemukan.", "Endpoint not found.", 404)
            except ValidationError as ve:
                self._send_error_json(ve.code, ve.message_id, ve.message_en, ve.status)
            except Exception:
                self._send_error_json("INTERNAL_ERROR", "Kesalahan internal server lokal.", "Internal local server error.", 500)

        def do_PUT(self) -> None:
            path = urlparse(self.path).path.rstrip("/") or "/"
            try:
                if path == "/api/account/settings":
                    acc_id = store.authenticate(self._extract_bearer())
                    body = self._read_json_body()
                    self._send_ok(store.update_settings(acc_id, body), status=200)
                    return
                if path == "/api/account/sync":
                    acc_id = store.authenticate(self._extract_bearer())
                    body = self._read_json_body()
                    self._send_ok(store.sync_account(acc_id, body), status=200)
                    return
                self._send_error_json("NOT_FOUND", "Endpoint tidak ditemukan.", "Endpoint not found.", 404)
            except ValidationError as ve:
                self._send_error_json(ve.code, ve.message_id, ve.message_en, ve.status)
            except Exception:
                self._send_error_json("INTERNAL_ERROR", "Kesalahan internal server lokal.", "Internal local server error.", 500)

    return MopoRequestHandler


def create_server(host: str = "127.0.0.1", port: int = 8085, data_dir: Optional[Path] = None, quiet: bool = False) -> ThreadingHTTPServer:
    resolved_data = data_dir if data_dir is not None else (Path(__file__).resolve().parent / "data")
    store = MopoLocalStore(resolved_data)
    handler_cls = make_handler(store, quiet=quiet)
    return ThreadingHTTPServer((host, port), handler_cls)


def main() -> None:
    parser = argparse.ArgumentParser(description="MOPO Local Backend Server (100% Python Stdlib)")
    parser.add_argument("--host", default="127.0.0.1", help="Bind host (default: 127.0.0.1 loopback-only; gunakan 'adb reverse tcp:8085 tcp:8085' untuk HP fisik USB)")
    parser.add_argument("--port", type=int, default=8085, help="Bind port (default: 8085)")
    args = parser.parse_args()

    data_dir = Path(__file__).resolve().parent / "data"
    srv = create_server(host=args.host, port=args.port, data_dir=data_dir)
    print(f"MOPO Local Backend aktif di http://{args.host}:{args.port}")
    print(f"Folder penyimpanan data : {data_dir}")
    print("Tekan Ctrl+C untuk menghentikan server.")
    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        print("\nServer MOPO Local Backend dihentikan.")
    finally:
        srv.server_close()


if __name__ == "__main__":
    main()
