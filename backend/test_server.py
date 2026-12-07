import json
import os
import tempfile
import threading
import unittest
from urllib import error, request

from server import create_server, normalize_postgres_url


class BackendIntegrationTests(unittest.TestCase):
    def setUp(self) -> None:
        self.tmp_dir = tempfile.TemporaryDirectory()
        self.db_path = os.path.join(self.tmp_dir.name, "test.db")
        self.server = create_server(host="127.0.0.1", port=0, db_path=self.db_path, database_url="")
        self.port = self.server.server_address[1]
        self.base_url = f"http://127.0.0.1:{self.port}"
        self.thread = threading.Thread(target=self.server.serve_forever, daemon=True)
        self.thread.start()

    def tearDown(self) -> None:
        self.server.shutdown()
        self.server.server_close()
        self.server.db.close()  # type: ignore[attr-defined]
        self.tmp_dir.cleanup()

    def _req(
        self,
        method: str,
        path: str,
        body: dict | None = None,
        token: str | None = None,
    ) -> tuple[int, dict]:
        headers = {"Content-Type": "application/json"}
        if token:
            headers["Authorization"] = f"Bearer {token}"
        data = json.dumps(body).encode("utf-8") if body is not None else None
        req = request.Request(f"{self.base_url}{path}", data=data, headers=headers, method=method)
        try:
            with request.urlopen(req) as resp:
                return resp.status, json.loads(resp.read().decode("utf-8"))
        except error.HTTPError as e:
            return e.code, json.loads(e.read().decode("utf-8"))

    def test_normalize_postgres_url_adds_sslmode_for_aiven(self) -> None:
        raw = "postgres://avnadmin:pass@pg-demo.aivencloud.com:12345/defaultdb"
        self.assertEqual(
            normalize_postgres_url(raw),
            "postgresql://avnadmin:pass@pg-demo.aivencloud.com:12345/defaultdb?sslmode=require",
        )
        already = "postgresql://avnadmin:pass@pg-demo.aivencloud.com:12345/defaultdb?sslmode=require"
        self.assertEqual(normalize_postgres_url(already), already)

    def test_health_and_clean_initial_database(self) -> None:
        status, health = self._req("GET", "/health")
        self.assertEqual(status, 200)
        self.assertEqual(health["status"], "ok")
        self.assertEqual(health["database"], "sqlite")

        # No fake/dummy users or groups pre-seeded
        s_search, res_search = self._req("GET", "/users/search?q=")
        self.assertEqual(s_search, 200)
        self.assertEqual(res_search["users"], [])

        s_groups, res_groups = self._req("GET", "/groups")
        self.assertEqual(s_groups, 200)
        self.assertEqual(res_groups["groups"], [])

    def test_register_search_friend_request_accept_and_dm(self) -> None:
        s1, r1 = self._req("POST", "/auth/register", {"username": "AlphaSlayer", "password": "secret123"})
        self.assertEqual(s1, 201)
        self.assertEqual(r1["user"]["totalRepsCount"], 0)
        self.assertEqual(r1["user"]["level"], 1)
        self.assertEqual(r1["user"]["unlockedBadgeIds"], [])
        tok1 = r1["token"]

        s2, r2 = self._req("POST", "/auth/register", {"username": "BetaSlayer", "password": "secret123"})
        self.assertEqual(s2, 201)
        tok2 = r2["token"]

        s_search, res_search = self._req("GET", "/users/search?q=Beta", token=tok1)
        self.assertEqual(s_search, 200)
        self.assertEqual(len(res_search["users"]), 1)
        self.assertEqual(res_search["users"][0]["username"], "BetaSlayer")

        s_req, res_req = self._req("POST", "/friends/request", {"targetUsername": "BetaSlayer"}, token=tok1)
        self.assertEqual(s_req, 201)
        self.assertEqual(res_req["status"], "outgoing_pending")

        s_f, res_f = self._req("GET", "/friends", token=tok2)
        self.assertEqual(s_f, 200)
        self.assertEqual(len(res_f["incomingRequests"]), 1)
        req_id = res_f["incomingRequests"][0]["requestId"]

        s_acc, res_acc = self._req("POST", "/friends/respond", {"requestId": req_id, "action": "accept"}, token=tok2)
        self.assertEqual(s_acc, 200)
        self.assertEqual(res_acc["status"], "friends")

        # Public profile lookup shows real friendship status
        s_prof, res_prof = self._req("GET", "/users/BetaSlayer", token=tok1)
        self.assertEqual(s_prof, 200)
        self.assertEqual(res_prof["user"]["friendshipStatus"], "friends")

        channel = "dm:alphaslayer:betaslayer"
        s_msg, _ = self._req("POST", f"/chats/{channel}/messages", {"text": "Challenge accepted!"}, token=tok1)
        self.assertEqual(s_msg, 201)

        s_get, res_get = self._req("GET", f"/chats/{channel}/messages", token=tok2)
        self.assertEqual(s_get, 200)
        self.assertEqual(res_get["messages"][-1]["text"], "Challenge accepted!")
        self.assertFalse(res_get["messages"][-1]["isSelf"])

    def test_squad_creation_requires_1000_pushups(self) -> None:
        _, reg = self._req("POST", "/auth/register", {"username": "SquadGrinder", "password": "password"})
        tok = reg["token"]

        # Blocked below 1000 push-ups
        s_fail, res_fail = self._req(
            "POST",
            "/groups",
            {"name": "Titan Clan", "description": "Elite 1000+ squad"},
            token=tok,
        )
        self.assertEqual(s_fail, 403)
        self.assertIn("1,000", res_fail["error"])

        # Complete 1000 reps
        s_match, res_match = self._req(
            "POST",
            "/matches/complete",
            {"validReps": 1000, "invalidAttempts": 0, "durationSec": 60, "setsCompleted": 1, "voiceCoachEnabled": True},
            token=tok,
        )
        self.assertEqual(s_match, 200)
        self.assertEqual(res_match["user"]["totalRepsCount"], 1000)

        # Now allowed!
        s_ok, res_ok = self._req(
            "POST",
            "/groups",
            {"name": "Titan Clan", "description": "Elite 1000+ squad"},
            token=tok,
        )
        self.assertEqual(s_ok, 201)
        self.assertEqual(res_ok["group"]["name"], "Titan Clan")
        self.assertTrue(res_ok["group"]["joined"])

    def test_match_completion_unlocks_badges_and_story(self) -> None:
        _, reg = self._req("POST", "/auth/register", {"username": "Rookie99", "password": "password"})
        tok = reg["token"]

        s_match, res_match = self._req(
            "POST",
            "/matches/complete",
            {
                "validReps": 10,
                "invalidAttempts": 0,
                "durationSec": 25,
                "storyQuestId": "stage_1",
                "setsCompleted": 1,
                "voiceCoachEnabled": True,
            },
            token=tok,
        )
        self.assertEqual(s_match, 200)
        self.assertTrue(res_match["storyPassed"])
        self.assertIn("stage_1", res_match["user"]["completedStoryQuestIds"])
        self.assertIn("rep_1", res_match["user"]["unlockedBadgeIds"])
        self.assertIn("pb_10", res_match["user"]["unlockedBadgeIds"])
        self.assertIn("story_1", res_match["user"]["unlockedBadgeIds"])

    def test_keepalive_endpoint_and_worker_crud_and_ping(self) -> None:
        status, res = self._req("GET", "/keepalive")
        self.assertEqual(status, 200)
        self.assertEqual(res["status"], "ok")
        pulse = res["dbPulse"]
        self.assertTrue(pulse["ok"])
        self.assertTrue(pulse["verifiedRead"])
        self.assertTrue(pulse["deleted"])
        self.assertEqual(pulse["remainingRows"], 0)
        self.assertTrue(pulse["word"].startswith("slayer_pulse_"))

        # Verify KeepAliveWorker can both run DB CRUD and ping the server URL
        worker = self.server.keepalive  # type: ignore[attr-defined]
        worker.self_ping_url = f"{self.base_url}/health"
        result = worker.run_once()
        self.assertIsNone(result["error"])
        self.assertEqual(result["httpStatus"], 200)
        self.assertTrue(result["dbPulse"]["ok"])
        self.assertEqual(result["dbPulse"]["remainingRows"], 0)
        self.assertEqual(result["runs"], 1)

    def test_matchmaking_wait_cancel_and_two_player_match(self) -> None:
        _, r1 = self._req("POST", "/auth/register", {"username": "QueueAlpha", "password": "password"})
        _, r2 = self._req("POST", "/auth/register", {"username": "QueueBeta", "password": "password"})
        tok1 = r1["token"]
        tok2 = r2["token"]

        # Player 1 joins queue and waits
        s_j1, res_j1 = self._req("POST", "/matchmaking/join", {"durationSec": 60}, token=tok1)
        self.assertEqual(s_j1, 200)
        self.assertEqual(res_j1["status"], "searching")

        # Polling status keeps Player 1 waiting
        s_st1, res_st1 = self._req("GET", "/matchmaking/status", token=tok1)
        self.assertEqual(s_st1, 200)
        self.assertEqual(res_st1["status"], "searching")

        # Player 1 can cancel anytime at will
        s_can, res_can = self._req("POST", "/matchmaking/cancel", {}, token=tok1)
        self.assertEqual(s_can, 200)
        self.assertEqual(res_can["status"], "cancelled")
        _, res_idle = self._req("GET", "/matchmaking/status", token=tok1)
        self.assertEqual(res_idle["status"], "idle")

        # Player 1 joins again, then Player 2 joins -> both match!
        self._req("POST", "/matchmaking/join", {"durationSec": 60}, token=tok1)
        s_j2, res_j2 = self._req("POST", "/matchmaking/join", {"durationSec": 60}, token=tok2)
        self.assertEqual(s_j2, 200)
        self.assertEqual(res_j2["status"], "matched")
        match_id = res_j2["match"]["matchId"]
        self.assertEqual(res_j2["match"]["opponent"]["username"], "QueueAlpha")

        # Player 1 polls and discovers the match too
        s_poll1, res_poll1 = self._req("GET", "/matchmaking/status", token=tok1)
        self.assertEqual(s_poll1, 200)
        self.assertEqual(res_poll1["status"], "matched")
        self.assertEqual(res_poll1["match"]["matchId"], match_id)
        self.assertEqual(res_poll1["match"]["opponent"]["username"], "QueueBeta")

        # Live rep sync between players
        s_p1, _ = self._req("POST", f"/matches/live/{match_id}/progress", {"reps": 14, "finished": False}, token=tok1)
        self.assertEqual(s_p1, 200)
        s_p2, res_p2 = self._req("POST", f"/matches/live/{match_id}/progress", {"reps": 18, "finished": True}, token=tok2)
        self.assertEqual(s_p2, 200)
        self.assertEqual(res_p2["match"]["myReps"], 18)
        self.assertEqual(res_p2["match"]["opponentReps"], 14)


if __name__ == "__main__":
    unittest.main()
