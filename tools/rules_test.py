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
print(f"{sum(results)}/{len(results)} passed")
sys.exit(0 if all(results) else 1)
