#!/usr/bin/env python3
# Checks database.rules.json against the Firebase emulator.
# Run:  firebase emulators:start --only database --project demo-ludo   (from the repo root), then:  python3 tools/rules_test.py
# The emulator answers 401 for a rule that denies (and for a failed .validate).
import json, base64, urllib.request, sys

BASE = "http://127.0.0.1:9000"
NS = "demo-ludo-default-rtdb"

def tok(uid):
    def b64(d): return base64.urlsafe_b64encode(json.dumps(d).encode()).decode().rstrip("=")
    return b64({"alg": "none", "kid": "fakekid", "typ": "JWT"}) + "." + b64({"sub": uid, "user_id": uid, "iat": 1, "exp": 9999999999, "aud": "demo-ludo", "iss": "https://securetoken.google.com/demo-ludo", "firebase": {"sign_in_provider": "anonymous"}}) + "."

def req(method, path, uid=None, body=None):
    url = f"{BASE}/{path}.json?ns={NS}" + (f"&auth={tok(uid)}" if uid else "")
    data = json.dumps(body).encode() if body is not None else None
    r = urllib.request.Request(url, data=data, method=method)
    try:
        with urllib.request.urlopen(r) as resp: return resp.status
    except urllib.error.HTTPError as e:
        return e.code

def member(name): return {"uid": name, "name": name, "avatar": "x", "joinedAt": 1, "online": True}

room = {"code": "123456", "host": "alice", "status": "LOBBY", "ruleset": "CLASSIC", "maxPlayers": 4, "createdAt": 1,
        "members": {"alice": member("alice")}}
results = []
def check(label, got, want):
    ok = got == want
    results.append(ok)
    print(("PASS " if ok else "FAIL ") + f"{label}: got {got}, want {want}")

check("unauthenticated read denied", req("GET", "rooms/123456"), 401)
check("create own room", req("PUT", "rooms/123456", "alice", room), 200)
check("create room claiming someone else as host denied", req("PUT", "rooms/654321", "eve", dict(room, code="654321")), 401)
check("signed-in user can read", req("GET", "rooms/123456", "bob"), 200)
joined = json.loads(json.dumps(room)); joined["members"]["bob"] = member("bob")
check("join lobby by adding self", req("PUT", "rooms/123456", "bob", joined), 200)
evil = json.loads(json.dumps(joined)); evil["members"]["mallory"] = member("mallory"); evil["host"] = "eve"
check("outsider cannot add someone else", req("PUT", "rooms/123456", "eve", evil), 401)
playing = json.loads(json.dumps(joined)); playing["status"] = "PLAYING"
check("member can update game", req("PUT", "rooms/123456", "alice", playing), 200)
late = json.loads(json.dumps(playing)); late["members"]["carl"] = member("carl")
check("cannot join after start", req("PUT", "rooms/123456", "carl", late), 401)
check("outsider cannot delete room", req("DELETE", "rooms/123456", "eve"), 401)
check("member presence flag write", req("PUT", "rooms/123456/members/bob/online", "bob", False), 200)
check("ghost member (no name) rejected", req("PUT", "rooms/123456/members/ghost/online", "bob", False), 400 if False else 401)
bad = json.loads(json.dumps(playing)); bad["code"] = "999999"
check("code must match key", req("PUT", "rooms/123456", "alice", bad), 401)
save = {"profile": {"name": "Alice", "played": 3, "wins": 2}, "economy": {"coins": 900}, "updatedAt": 5}
check("player can save own progress", req("PUT", "users/alice/save", "alice", save), 200)
check("player can read own progress", req("GET", "users/alice/save", "alice"), 200)
check("others cannot read someone's progress", req("GET", "users/alice/save", "bob"), 401)
check("others cannot overwrite someone's progress", req("PUT", "users/alice/save", "bob", save), 401)
check("save must have profile, economy and updatedAt", req("PUT", "users/alice/save", "alice", {"profile": {"name": "x"}}), 401)
check("player can delete own data", req("DELETE", "users/alice", "alice"), 200)
TS = {".sv": "timestamp"}
# Reactions: only room members, only their own slot.
check("member sends a reaction", req("PUT", "reactions/123456/bob", "bob", {"k": "e:😂", "at": TS}), 200)
check("member reads reactions", req("GET", "reactions/123456", "alice"), 200)
check("outsider cannot read reactions", req("GET", "reactions/123456", "eve"), 401)
check("outsider cannot react", req("PUT", "reactions/123456/eve", "eve", {"k": "e:😂", "at": TS}), 401)
check("cannot react as someone else", req("PUT", "reactions/123456/alice", "bob", {"k": "e:😂", "at": TS}), 401)
check("reaction text is limited", req("PUT", "reactions/123456/bob", "bob", {"k": "x" * 40, "at": TS}), 401)
check("member can clear the room's reactions", req("DELETE", "reactions/123456", "alice"), 200)
# Referrals: a new player credits whoever invited them, once.
check("new player records their referrer", req("PUT", "referrals/alice/newbie", "newbie", TS), 200)
check("cannot record twice", req("PUT", "referrals/alice/newbie", "newbie", TS), 401)
check("cannot refer yourself", req("PUT", "referrals/alice/alice", "alice", TS), 401)
check("cannot fake someone else's referral", req("PUT", "referrals/alice/other", "newbie", TS), 401)
check("referrer reads own referrals", req("GET", "referrals/alice", "alice"), 200)
check("others cannot read referrals", req("GET", "referrals/alice", "bob"), 401)
# Weekly leaderboard: one win at a time, at most one a minute.
entry = {"name": "Bob", "avatar": "x", "wins": 1, "at": TS}
check("first win on the board", req("PUT", "leaderboard/2026-W50/bob", "bob", entry), 200)
check("another win within a minute is refused", req("PUT", "leaderboard/2026-W50/bob", "bob", dict(entry, wins=2)), 401)
check("cannot jump ahead", req("PUT", "leaderboard/2026-W50/carl", "carl", dict(entry, wins=50)), 401)
check("cannot write someone else's entry", req("PUT", "leaderboard/2026-W50/carl", "bob", entry), 401)
check("quick match pointer can be set", req("PUT", "matchmaking/CLASSIC_4", "bob", {"code": "123456", "at": 1}), 200)
check("quick match pointer readable", req("GET", "matchmaking/CLASSIC_4", "carl"), 200)
check("quick match pointer can be cleared", req("DELETE", "matchmaking/CLASSIC_4", "carl"), 200)
check("unknown quick match key refused", req("PUT", "matchmaking/HACK_9", "bob", {"code": "123456", "at": 1}), 401)
check("bad room code refused", req("PUT", "matchmaking/QUICK_2", "bob", {"code": "x", "at": 1}), 401)
check("signed out cannot touch quick match", req("PUT", "matchmaking/QUICK_2", None, {"code": "123456", "at": 1}), 401)
check("anyone signed in can read the board", req("GET", "leaderboard/2026-W50", "eve"), 200)
print(f"{sum(results)}/{len(results)} passed")
sys.exit(0 if all(results) else 1)
