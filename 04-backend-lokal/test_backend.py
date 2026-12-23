#!/usr/bin/env python3
"""Automated integration & security test suite for MOPO Local Backend (04-backend-lokal)."""

from __future__ import annotations

import json
import sqlite3
import tempfile
import threading
import unittest
import urllib.error
import urllib.request
from pathlib import Path

from server import create_server


class MopoLocalBackendTest(unittest.TestCase):
    def setUp(self) -> None:
        self.tmp = tempfile.TemporaryDirectory()
        self.data_dir = Path(self.tmp.name)
        self.server = create_server(host="127.0.0.1", port=0, data_dir=self.data_dir, quiet=True)
        self.port = self.server.server_address[1]
        self.base_url = f"http://127.0.0.1:{self.port}"
        self.thread = threading.Thread(target=self.server.serve_forever, daemon=True)
        self.thread.start()

    def tearDown(self) -> None:
        self.server.shutdown()
        self.server.server_close()
        self.tmp.cleanup()

    def _req(self, method: str, path: str, body: dict | None = None, token: str | None = None, origin: str | None = None) -> tuple[int, dict, dict]:
        headers = {"Content-Type": "application/json"}
        if token:
            headers["Authorization"] = f"Bearer {token}"
        if origin:
            headers["Origin"] = origin
        data = json.dumps(body).encode("utf-8") if body is not None else None
        req = urllib.request.Request(self.base_url + path, data=data, headers=headers, method=method)
        try:
            with urllib.request.urlopen(req, timeout=5) as resp:
                raw_text = resp.read().decode("utf-8")
                parsed = json.loads(raw_text) if raw_text else {}
                return resp.status, parsed, dict(resp.headers)
        except urllib.error.HTTPError as e:
            raw_text = e.read().decode("utf-8")
            parsed = json.loads(raw_text) if raw_text else {}
            return e.code, parsed, dict(e.headers)

    def test_01_health_and_cors(self) -> None:
        st, js, hdrs = self._req("GET", "/api/health", origin="null")
        self.assertEqual(st, 200)
        self.assertTrue(js["ok"])
        self.assertEqual(js["data"]["service"], "mopo-local-backend")
        self.assertEqual(js["data"]["schemaVersion"], 2)
        self.assertEqual(hdrs.get("Access-Control-Allow-Origin"), "null")

    def test_02_register_login_logout_and_zero_secrets_in_mirror(self) -> None:
        st, js, _ = self._req(
            "POST",
            "/api/auth/register",
            {
                "username": "rina_ugm",
                "password": "password123",
                "displayName": "Rina",
                "email": "rina@mopo.local",
                "initialSettings": {
                    "languageCode": "id",
                    "themeMode": "light",
                    "defaultArea": "UGM_POGUNG",
                    "dailyBudgetIdr": 50000,
                    "monthlyBudgetIdr": 1500000,
                    "useGps": True,
                    "onboardingCompleted": True,
                },
            },
        )
        self.assertEqual(st, 201)
        token = js["data"]["token"]
        self.assertTrue(len(token) >= 32)
        self.assertEqual(js["data"]["account"]["username"], "rina_ugm")

        # Duplicate registration rejected
        st_dup, js_dup, _ = self._req("POST", "/api/auth/register", {"username": "rina_ugm", "password": "password123", "displayName": "Rina 2"})
        self.assertEqual(st_dup, 409)
        self.assertEqual(js_dup["error"]["code"], "USERNAME_TAKEN")

        # Mirror JSON created & contains ZERO secrets
        mirror = self.data_dir / "accounts" / "rina_ugm.json"
        self.assertTrue(mirror.exists())
        mirror_text = mirror.read_text(encoding="utf-8")
        for forbidden in ("password123", "password_hash", "passwordHash", "password_salt", "passwordSalt", "token_hash", token):
            self.assertNotIn(forbidden, mirror_text)

        # Password stored as PBKDF2 hex (64 chars), NOT plaintext in SQLite
        conn = sqlite3.connect(str(self.data_dir / "mopo_backend.db"))
        try:
            row = conn.execute("SELECT password_hash, password_salt FROM accounts WHERE username = 'rina_ugm'").fetchone()
            self.assertEqual(len(row[0]), 64)
            self.assertEqual(len(row[1]), 32)
            self.assertNotEqual(row[0], "password123")
        finally:
            conn.close()

        # Wrong password rejected
        st_bad, _, _ = self._req("POST", "/api/auth/login", {"username": "rina_ugm", "password": "wrongpassword"})
        self.assertEqual(st_bad, 401)

        # Valid login succeeds
        st_in, js_in, _ = self._req("POST", "/api/auth/login", {"username": "rina_ugm", "password": "password123"})
        self.assertEqual(st_in, 200)
        token2 = js_in["data"]["token"]

        # Logout revokes token2
        st_out, js_out, _ = self._req("POST", "/api/auth/logout", {}, token=token2)
        self.assertEqual(st_out, 200)
        self.assertTrue(js_out["data"]["loggedOut"])

        # Revoked token rejected on /api/account/me
        st_me, _, _ = self._req("GET", "/api/account/me", token=token2)
        self.assertEqual(st_me, 401)

    def test_03_settings_habits_idempotency_and_multi_account_isolation(self) -> None:
        _, reg_a, _ = self._req("POST", "/api/auth/register", {"username": "rina_ugm", "password": "password123", "displayName": "Rina"})
        _, reg_b, _ = self._req("POST", "/api/auth/register", {"username": "budi_gejayan", "password": "password456", "displayName": "Budi"})
        tok_a = reg_a["data"]["token"]
        tok_b = reg_b["data"]["token"]

        # Update settings for Account A
        st_s, js_s, _ = self._req(
            "PUT",
            "/api/account/settings",
            {
                "displayName": "Rina Jogja",
                "languageCode": "en",
                "themeMode": "dark",
                "defaultArea": "GEJAYAN",
                "dailyBudgetIdr": 65000,
                "monthlyBudgetIdr": 1800000,
                "useGps": False,
                "onboardingCompleted": True,
            },
            token=tok_a,
        )
        self.assertEqual(st_s, 200)
        self.assertEqual(js_s["data"]["settings"]["themeMode"], "dark")
        self.assertEqual(js_s["data"]["account"]["displayName"], "Rina Jogja")

        # Reject non-integer float Rupiah
        st_fl, _, _ = self._req("PUT", "/api/account/settings", {"dailyBudgetIdr": 50000.5}, token=tok_a)
        self.assertEqual(st_fl, 400)

        # Record habit events for Account A (including idempotent duplicate)
        ev1 = {
            "clientEventId": "evt_001",
            "eventType": "SOLO_DECISION",
            "category": "SOUPY",
            "area": "UGM_POGUNG",
            "restaurantId": "jogja_ugm_001",
            "restaurantName": "Warung Soto Pogung Sari",
            "mealSlot": "LUNCH",
            "occurredAt": 1765860000000,
        }
        st_e1, js_e1, _ = self._req("POST", "/api/account/habits/event", ev1, token=tok_a)
        self.assertEqual(st_e1, 201)
        self.assertFalse(js_e1["data"]["deduplicated"])

        st_e1_dup, js_e1_dup, _ = self._req("POST", "/api/account/habits/event", ev1, token=tok_a)
        self.assertEqual(st_e1_dup, 200)
        self.assertTrue(js_e1_dup["data"]["deduplicated"])

        ev2 = {
            "clientEventId": "evt_002",
            "eventType": "EXPENSE_LOGGED",
            "category": "SOUPY",
            "area": "UGM_POGUNG",
            "restaurantId": "jogja_ugm_001",
            "restaurantName": "Warung Soto Pogung Sari",
            "amountIdr": 14000,
            "mealSlot": "LUNCH",
            "occurredAt": 1765861000000,
        }
        st_e2, js_e2, _ = self._req("POST", "/api/account/habits/event", ev2, token=tok_a)
        self.assertEqual(st_e2, 201)
        hab_a = js_e2["data"]["habits"]
        self.assertEqual(hab_a["topCategory"], "SOUPY")
        self.assertEqual(hab_a["favoriteArea"], "UGM_POGUNG")
        self.assertEqual(hab_a["avgMealSpendIdr"], 14000)
        self.assertEqual(hab_a["totalSoloDecisions"], 1)
        self.assertEqual(hab_a["totalExpensesCount"], 1)
        self.assertEqual(hab_a["peakMealSlot"], "LUNCH")
        self.assertEqual(hab_a["topRestaurantName"], "Warung Soto Pogung Sari")

        # Verify Account B is completely isolated
        st_mb, js_mb, _ = self._req("GET", "/api/account/me", token=tok_b)
        self.assertEqual(st_mb, 200)
        self.assertEqual(js_mb["data"]["settings"]["languageCode"], "id")
        self.assertEqual(js_mb["data"]["settings"]["themeMode"], "light")
        self.assertEqual(js_mb["data"]["habits"]["totalSoloDecisions"], 0)
        self.assertEqual(js_mb["data"]["habits"]["totalExpensesCount"], 0)

        # Verify Sync endpoint merges pendingEvents
        st_sy, js_sy, _ = self._req(
            "PUT",
            "/api/account/sync",
            {
                "displayName": "Budi Gejayan",
                "settings": {
                    "languageCode": "id",
                    "themeMode": "dark",
                    "defaultArea": "SETURAN",
                    "dailyBudgetIdr": 75000,
                    "monthlyBudgetIdr": 2000000,
                    "useGps": True,
                    "onboardingCompleted": True,
                    "updatedAt": 1999999999000,
                },
                "pendingEvents": [
                    {
                        "clientEventId": "b_evt_1",
                        "eventType": "GROUP_DECISION",
                        "category": "GRILLED",
                        "area": "SETURAN",
                        "restaurantId": "jogja_seturan_014",
                        "restaurantName": "Sate Ayam Bakar Seturan",
                        "mealSlot": "DINNER",
                        "occurredAt": 1765890000000,
                    }
                ],
            },
            token=tok_b,
        )
        self.assertEqual(st_sy, 200)
        self.assertEqual(js_sy["data"]["settings"]["defaultArea"], "SETURAN")
        self.assertEqual(js_sy["data"]["habits"]["topCategory"], "GRILLED")
        self.assertEqual(js_sy["data"]["habits"]["totalGroupDecisions"], 1)

        # Both separate account JSON mirrors exist on disk
        self.assertTrue((self.data_dir / "accounts" / "rina_ugm.json").exists())
        self.assertTrue((self.data_dir / "accounts" / "budi_gejayan.json").exists())

    def test_04_payload_too_large_and_validation(self) -> None:
        huge = {"username": "abc", "password": "x" * 70_000}
        st, js, _ = self._req("POST", "/api/auth/register", huge)
        self.assertEqual(st, 413)
        self.assertEqual(js["error"]["code"], "PAYLOAD_TOO_LARGE")

        st_res, _, _ = self._req("POST", "/api/auth/register", {"username": "local_default", "password": "password123", "displayName": "X"})
        self.assertEqual(st_res, 400)

    def test_05_bug011_register_display_name_null_and_blank_fallback(self) -> None:
        # displayName: null -> fallback safely to username
        st_null, js_null, _ = self._req(
            "POST",
            "/api/auth/register",
            {"username": "tester_null", "password": "password123", "displayName": None},
        )
        self.assertEqual(st_null, 201)
        self.assertTrue(js_null["ok"])
        self.assertEqual(js_null["data"]["account"]["displayName"], "tester_null")
        token_null = js_null["data"]["token"]

        mirror_null = self.data_dir / "accounts" / "tester_null.json"
        self.assertTrue(mirror_null.exists())
        mirror_text = mirror_null.read_text(encoding="utf-8")
        self.assertEqual(json.loads(mirror_text)["account"]["displayName"], "tester_null")
        for secret in ("password123", "password_hash", "password_salt", token_null):
            self.assertNotIn(secret, mirror_text)

        # displayName omitted -> fallback to username
        st_omit, js_omit, _ = self._req(
            "POST",
            "/api/auth/register",
            {"username": "tester_omit", "password": "password123"},
        )
        self.assertEqual(st_omit, 201)
        self.assertEqual(js_omit["data"]["account"]["displayName"], "tester_omit")

        # displayName empty / whitespace -> fallback to username
        st_blank, js_blank, _ = self._req(
            "POST",
            "/api/auth/register",
            {"username": "tester_blank", "password": "password123", "displayName": "   "},
        )
        self.assertEqual(st_blank, 201)
        self.assertEqual(js_blank["data"]["account"]["displayName"], "tester_blank")

        # Invalid displayName types or > 30 chars still rejected with 400
        for bad_name in (12345, True, ["Rina"], "a" * 31):
            st_bad, js_bad, _ = self._req(
                "POST",
                "/api/auth/register",
                {"username": "tester_bad_name", "password": "password123", "displayName": bad_name},
            )
            self.assertEqual(st_bad, 400)
            self.assertEqual(js_bad["error"]["code"], "VALIDATION_ERROR")

    def test_06_bug011_sync_habits_validation_and_zero_corruption(self) -> None:
        st_reg, js_reg, _ = self._req(
            "POST",
            "/api/auth/register",
            {"username": "sync_guard", "password": "password123", "displayName": "Sync Guard"},
        )
        self.assertEqual(st_reg, 201)
        token = js_reg["data"]["token"]

        # Baseline valid sync
        base_ts = 1999999990000
        st_base, js_base, _ = self._req(
            "PUT",
            "/api/account/sync",
            {
                "displayName": "Sync Baseline",
                "habits": {
                    "topCategory": "SOUPY",
                    "favoriteArea": "UGM_POGUNG",
                    "avgMealSpendIdr": 18000,
                    "totalSoloDecisions": 2,
                    "totalGroupDecisions": 1,
                    "totalExpensesCount": 3,
                    "peakMealSlot": "LUNCH",
                    "categoryCounts": {"SOUPY": 4, "FRIED": 2},
                    "topRestaurantId": "jogja_ugm_001",
                    "topRestaurantName": "Warung Soto Pogung Sari",
                    "updatedAt": base_ts,
                },
                "pendingEvents": [],
            },
            token=token,
        )
        self.assertEqual(st_base, 200)
        self.assertEqual(js_base["data"]["habits"]["avgMealSpendIdr"], 18000)
        self.assertEqual(js_base["data"]["habits"]["categoryCounts"]["SOUPY"], 4)
        self.assertEqual(js_base["data"]["habits"]["categoryCounts"]["FRIED"], 2)

        mirror_path = self.data_dir / "accounts" / "sync_guard.json"
        baseline_mirror_text = mirror_path.read_text(encoding="utf-8")

        def _snapshot_db() -> tuple:
            conn = sqlite3.connect(str(self.data_dir / "mopo_backend.db"))
            try:
                acc = conn.execute(
                    "SELECT display_name FROM accounts WHERE username = 'sync_guard'"
                ).fetchone()
                hab = conn.execute(
                    """
                    SELECT avg_meal_spend_idr, total_solo_decisions, total_group_decisions,
                           total_expenses_count, category_counts_json, updated_at
                    FROM user_habits
                    WHERE account_id = (SELECT account_id FROM accounts WHERE username = 'sync_guard')
                    """
                ).fetchone()
                return (acc, hab)
            finally:
                conn.close()

        baseline_db = _snapshot_db()

        # All invalid habit payloads MUST return 400 VALIDATION_ERROR and leave DB & mirror intact
        invalid_habits_cases = [
            # Negative categoryCounts (original BUG-011 repro)
            {"categoryCounts": {"SOUPY": -5, "FRIED": 2}, "avgMealSpendIdr": 18000, "totalSoloDecisions": 5, "updatedAt": base_ts + 1000},
            # Boolean categoryCounts (bool is subclass of int in Python)
            {"categoryCounts": {"SOUPY": True}, "avgMealSpendIdr": 18000, "totalSoloDecisions": 5, "updatedAt": base_ts + 1000},
            # Float / string categoryCounts
            {"categoryCounts": {"SOUPY": 2.5}, "avgMealSpendIdr": 18000, "totalSoloDecisions": 5, "updatedAt": base_ts + 1000},
            {"categoryCounts": {"SOUPY": "3"}, "avgMealSpendIdr": 18000, "totalSoloDecisions": 5, "updatedAt": base_ts + 1000},
            # Category count above 1_000_000 cap
            {"categoryCounts": {"SOUPY": 1_000_001}, "avgMealSpendIdr": 18000, "totalSoloDecisions": 5, "updatedAt": base_ts + 1000},
            # Unknown category key
            {"categoryCounts": {"UNKNOWN_CAT": 1}, "avgMealSpendIdr": 18000, "totalSoloDecisions": 5, "updatedAt": base_ts + 1000},
            # Wrong container type for categoryCounts
            {"categoryCounts": [1, 2, 3], "avgMealSpendIdr": 18000, "totalSoloDecisions": 5, "updatedAt": base_ts + 1000},
            # avgMealSpendIdr > 50_000_000 (original BUG-011 repro)
            {"categoryCounts": {"SOUPY": 4}, "avgMealSpendIdr": 999_999_999, "totalSoloDecisions": 5, "updatedAt": base_ts + 1000},
            {"categoryCounts": {"SOUPY": 4}, "avgMealSpendIdr": 50_000_001, "totalSoloDecisions": 5, "updatedAt": base_ts + 1000},
            # Negative / bool / float avgMealSpendIdr
            {"categoryCounts": {"SOUPY": 4}, "avgMealSpendIdr": -1, "totalSoloDecisions": 5, "updatedAt": base_ts + 1000},
            {"categoryCounts": {"SOUPY": 4}, "avgMealSpendIdr": True, "totalSoloDecisions": 5, "updatedAt": base_ts + 1000},
            {"categoryCounts": {"SOUPY": 4}, "avgMealSpendIdr": 15000.5, "totalSoloDecisions": 5, "updatedAt": base_ts + 1000},
            # Invalid counter fields
            {"totalSoloDecisions": -2, "avgMealSpendIdr": 18000, "updatedAt": base_ts + 1000},
            {"totalGroupDecisions": False, "avgMealSpendIdr": 18000, "updatedAt": base_ts + 1000},
            {"totalExpensesCount": 1_000_001, "avgMealSpendIdr": 18000, "updatedAt": base_ts + 1000},
            # Even when updatedAt is omitted/stale, invalid values must STILL be rejected
            {"categoryCounts": {"SOUPY": -1}, "avgMealSpendIdr": 999_999_999},
            # Non-object habits
            "invalid-habits-string",
        ]

        for bad_habits in invalid_habits_cases:
            st_err, js_err, _ = self._req(
                "PUT",
                "/api/account/sync",
                {
                    "displayName": "Must Not Persist",
                    "habits": bad_habits,
                    "pendingEvents": [],
                },
                token=token,
            )
            self.assertEqual(st_err, 400, f"Expected 400 for habits={bad_habits!r}, got {st_err}: {js_err}")
            self.assertFalse(js_err["ok"])
            self.assertEqual(js_err["error"]["code"], "VALIDATION_ERROR")

        # Verify SQLite & mirror JSON were NOT modified or corrupted
        self.assertEqual(_snapshot_db(), baseline_db)
        self.assertEqual(mirror_path.read_text(encoding="utf-8"), baseline_mirror_text)

        # Valid upper bounds (avgMealSpendIdr = 50_000_000, categoryCounts = 1_000_000) pass 200 & write clean mirror
        st_max, js_max, _ = self._req(
            "PUT",
            "/api/account/sync",
            {
                "habits": {
                    "topCategory": "GRILLED",
                    "favoriteArea": "GEJAYAN",
                    "avgMealSpendIdr": 50_000_000,
                    "totalSoloDecisions": 5,
                    "totalGroupDecisions": 2,
                    "totalExpensesCount": 4,
                    "peakMealSlot": "DINNER",
                    "categoryCounts": {"SOUPY": 0, "FRIED": 10, "BOILED": 0, "GRILLED": 1_000_000, "OTHER": 0},
                    "updatedAt": base_ts + 5000,
                },
                "pendingEvents": [],
            },
            token=token,
        )
        self.assertEqual(st_max, 200)
        self.assertEqual(js_max["data"]["habits"]["avgMealSpendIdr"], 50_000_000)
        self.assertEqual(js_max["data"]["habits"]["categoryCounts"]["GRILLED"], 1_000_000)

        updated_mirror_text = mirror_path.read_text(encoding="utf-8")
        updated_mirror_json = json.loads(updated_mirror_text)
        self.assertEqual(updated_mirror_json["habits"]["avgMealSpendIdr"], 50_000_000)
        self.assertEqual(updated_mirror_json["habits"]["categoryCounts"]["GRILLED"], 1_000_000)
        for forbidden in ("password123", "password_hash", "passwordHash", "password_salt", "passwordSalt", "token_hash", token):
            self.assertNotIn(forbidden, updated_mirror_text)

        # Valid zero lower bound (avgMealSpendIdr = 0, categoryCounts all 0) passes 200
        st_zero, js_zero, _ = self._req(
            "PUT",
            "/api/account/sync",
            {
                "habits": {
                    "avgMealSpendIdr": 0,
                    "totalSoloDecisions": 6,
                    "totalGroupDecisions": 2,
                    "totalExpensesCount": 4,
                    "categoryCounts": {"SOUPY": 0, "FRIED": 0, "BOILED": 0, "GRILLED": 0, "OTHER": 0},
                    "updatedAt": base_ts + 10000,
                },
                "pendingEvents": [],
            },
            token=token,
        )
        self.assertEqual(st_zero, 200)
        self.assertEqual(js_zero["data"]["habits"]["avgMealSpendIdr"], 0)

    def test_07_security_cors_foreign_origin_blocked(self) -> None:
        foreign_origins = (
            "https://evil.example.com",
            "http://192.168.1.10:8085",
            "http://localhost.evil.com",
            "http://127.0.0.1.evil.com",
        )
        for bad_origin in foreign_origins:
            st_g, _, hdrs_g = self._req("GET", "/api/health", origin=bad_origin)
            self.assertEqual(st_g, 200)
            self.assertIsNone(hdrs_g.get("Access-Control-Allow-Origin"))

            st_o, _, hdrs_o = self._req("OPTIONS", "/api/account/me", origin=bad_origin)
            self.assertEqual(st_o, 204)
            self.assertIsNone(hdrs_o.get("Access-Control-Allow-Origin"))

        for ok_origin in ("http://127.0.0.1:8085", "http://localhost:3000", "null"):
            st_ok, _, hdrs_ok = self._req("GET", "/api/health", origin=ok_origin)
            self.assertEqual(st_ok, 200)
            self.assertEqual(hdrs_ok.get("Access-Control-Allow-Origin"), ok_origin)

    def test_08_security_username_path_traversal_and_reserved_rejected(self) -> None:
        unsafe_usernames = (
            "../pwn",
            "..\\pwn",
            "a..b",
            "foo/bar",
            "foo\\bar",
            "..%2fpwn",
            "admin",
            "root",
            "system",
            "null",
            "undefined",
            "local_default",
        )
        for bad_user in unsafe_usernames:
            st, js, _ = self._req(
                "POST",
                "/api/auth/register",
                {"username": bad_user, "password": "password123", "displayName": "Test"},
            )
            self.assertEqual(st, 400, f"Unsafe username {bad_user!r} must be rejected")
            self.assertEqual(js["error"]["code"], "VALIDATION_ERROR")

        # No account JSON mirrors created
        self.assertEqual(list((self.data_dir / "accounts").glob("*.json")), [])

    def test_09_security_expired_and_missing_tokens_return_401(self) -> None:
        st_reg, js_reg, _ = self._req(
            "POST",
            "/api/auth/register",
            {"username": "exp_user", "password": "password123", "displayName": "Exp"},
        )
        self.assertEqual(st_reg, 201)
        token = js_reg["data"]["token"]

        # Force-expire session in SQLite
        conn = sqlite3.connect(str(self.data_dir / "mopo_backend.db"))
        try:
            conn.execute("UPDATE sessions SET expires_at = 1000")
            conn.commit()
        finally:
            conn.close()

        for method, path, payload in (
            ("GET", "/api/account/me", None),
            ("PUT", "/api/account/settings", {"themeMode": "dark"}),
            ("PUT", "/api/account/sync", {"pendingEvents": []}),
            ("POST", "/api/account/habits/event", {"eventType": "SOLO_DECISION", "category": "SOUPY"}),
        ):
            st_exp, js_exp, _ = self._req(method, path, payload, token=token)
            self.assertEqual(st_exp, 401, f"Expired token must return 401 on {method} {path}")
            self.assertEqual(js_exp["error"]["code"], "UNAUTHORIZED")

        # Missing token also returns 401
        st_no, js_no, _ = self._req("GET", "/api/account/me")
        self.assertEqual(st_no, 401)
        self.assertEqual(js_no["error"]["code"], "UNAUTHORIZED")

    def test_10_security_bool_and_float_budget_and_expense_rejected(self) -> None:
        _, js_reg, _ = self._req(
            "POST",
            "/api/auth/register",
            {"username": "budget_guard", "password": "password123", "displayName": "Budget"},
        )
        token = js_reg["data"]["token"]

        bad_settings_cases = (
            {"dailyBudgetIdr": True},
            {"monthlyBudgetIdr": False},
            {"dailyBudgetIdr": 50000.75},
            {"monthlyBudgetIdr": 1500000.25},
            {"dailyBudgetIdr": 60000, "monthlyBudgetIdr": 50000},
            {"dailyBudgetIdr": 50_000_001, "monthlyBudgetIdr": 100_000_000},
            {"dailyBudgetIdr": 4999},
        )
        for patch in bad_settings_cases:
            st, js, _ = self._req("PUT", "/api/account/settings", patch, token=token)
            self.assertEqual(st, 400, f"Budget patch {patch!r} must be rejected")
            self.assertEqual(js["error"]["code"], "VALIDATION_ERROR")

        bad_expense_amounts = (True, False, 15000.5, 0, -5000, 50_000_001)
        for bad_amt in bad_expense_amounts:
            st_ev, js_ev, _ = self._req(
                "POST",
                "/api/account/habits/event",
                {"eventType": "EXPENSE_LOGGED", "category": "FRIED", "amountIdr": bad_amt},
                token=token,
            )
            self.assertEqual(st_ev, 400, f"Expense amount {bad_amt!r} must be rejected")
            self.assertEqual(js_ev["error"]["code"], "VALIDATION_ERROR")


if __name__ == "__main__":
    unittest.main(verbosity=2)
