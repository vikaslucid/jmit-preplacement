#!/usr/bin/env python3
"""
Smoke test for a freshly deployed server: does the whole student journey work, and does email leave the building?

  python3 tools/smoke_test.py https://your-site.example
  python3 tools/smoke_test.py https://your-site.example --email you@jmit.ac.in
  SMOKE_ADMIN_EMAIL=... SMOKE_ADMIN_PASSWORD=... python3 tools/smoke_test.py https://your-site.example

It creates one throw-away student (smoke-<time>@example.invalid), runs the journey and deletes the student again.
--email asks the app to send a password-reset email to that address, so you can check your inbox (and spam).
The admin password is read from the environment, never from the command line, so it is not stored in shell history.
Uses only the standard library. Exit code 0 = everything passed.
"""
import json, os, sys, time, urllib.error, urllib.request

args = [a for a in sys.argv[1:] if not a.startswith("--")]
base = (args[0] if args else "http://localhost:8080").rstrip("/")
mail_to = sys.argv[sys.argv.index("--email") + 1] if "--email" in sys.argv else None
results = []


def call(method, path, body=None, token=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(base + path, data=data, method=method)
    if data is not None:
        req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            raw = r.read()
            return r.status, (json.loads(raw) if raw else None)
    except urllib.error.HTTPError as e:
        raw = e.read()
        try:
            return e.code, json.loads(raw)
        except Exception:
            return e.code, raw.decode("utf-8", "replace")[:200]
    except Exception as e:  # network error, TLS error, timeout
        return 0, str(e)


def check(name, ok, detail=""):
    results.append(ok)
    print(("PASS  " if ok else "FAIL  ") + name + ("" if ok else "   -> " + str(detail)[:200]))
    return ok


status, body = call("GET", "/api/health")
if not check("server is up (/api/health)", status == 200, (status, body)):
    print("\nCannot reach the server. Check the address, the firewall and that the app is running.")
    sys.exit(1)

email = f"smoke-{int(time.time())}@example.invalid"
password = "Smoke-Test-Pass-123"
status, mentors = call("GET", "/api/auth/mentors")
if not check("signup mentor list is public and has a mentor", status == 200 and isinstance(mentors, list) and len(mentors) > 0, (status, mentors)):
    print("\nStudents must pick a mentor at signup. Ask the Admin to create at least one mentor, then run this again.")
    sys.exit(1)
status, body = call("POST", "/api/auth/register",
                    {"name": "Smoke Test", "email": email, "password": password, "batch": "SMOKE", "consent": True})
check("signup without a mentor is refused", status == 400, (status, body))
status, body = call("POST", "/api/auth/register",
                    {"name": "Smoke Test", "email": email, "password": password, "batch": "SMOKE", "consent": True,
                     "mentorId": mentors[0]["id"]})
if not check("signup is accepted but waits for approval", status == 201 and body.get("pending") is True, (status, body)):
    print("\nRegistration failed. If ALLOWED_EMAIL_DOMAINS is set, example.invalid is blocked on purpose; "
          "temporarily clear it for this test, or register a test student by hand.")
    sys.exit(1)
status, _ = call("POST", "/api/auth/login", {"email": email, "password": password})
check("a student who is not approved yet cannot log in", status == 403, status)

# Every signup needs approval, so this test needs the Admin to approve (and later delete) the throw-away student.
admin_email, admin_pw = os.environ.get("SMOKE_ADMIN_EMAIL"), os.environ.get("SMOKE_ADMIN_PASSWORD")
if not (admin_email and admin_pw):
    print("\nSet SMOKE_ADMIN_EMAIL and SMOKE_ADMIN_PASSWORD so the Admin can approve the test student. "
          "The test student was left waiting; reject it in the Admin screen.")
    sys.exit(1)
status, body = call("POST", "/api/auth/login", {"email": admin_email, "password": admin_pw})
if not check("admin can log in", status == 200 and body.get("user", {}).get("role") == "HOD", (status, str(body)[:100])):
    sys.exit(1)
atoken = body["token"]
status, pend = call("GET", "/api/hod/pending", token=atoken)
sid = next((p["id"] for p in pend if p["email"] == email), None) if isinstance(pend, list) else None
check("admin sees the signup in the pending list", sid is not None, (status, str(pend)[:100]))
status, _ = call("PUT", f"/api/hod/students/{sid}/approve", token=atoken)
check("admin can approve the signup", status == 204, status)
status, body = call("POST", "/api/auth/login", {"email": email, "password": password})
token = body.get("token") if isinstance(body, dict) else None
status, body = call("POST", "/api/auth/login", {"email": email, "password": password})
check("student can log in", status == 200 and body.get("user", {}).get("role") == "STUDENT", (status, body))
status, body = call("POST", "/api/auth/login", {"email": email, "password": "wrong-password"})
check("wrong password is refused", status == 401, (status, body))

status, topics = call("GET", "/api/topics", token=token)
check("12 topics load", status == 200 and isinstance(topics, list) and len(topics) >= 12, (status, str(topics)[:100]))
topic = next((t for t in topics if t["code"] == "c"), topics[0]) if isinstance(topics, list) and topics else None
if topic:
    status, detail = call("GET", f"/api/topics/{topic['id']}", token=token)
    check("topic page has a handout", status == 200 and len(detail.get("handout") or "") > 200, (status, str(detail)[:100]))
    status, quiz = call("GET", f"/api/topics/{topic['id']}/quiz?level=BEGINNER", token=token)
    ok = status == 200 and len(quiz.get("questions", [])) >= 10
    check("a level test loads and has no answer key", ok and "correctIndex" not in json.dumps(quiz), (status, str(quiz)[:100]))
    if ok:
        answers = [{"questionId": q["id"], "selectedIndex": 0} for q in quiz["questions"]]
        status, result = call("POST", f"/api/topics/{topic['id']}/attempts",
                              {"answers": answers, "level": "BEGINNER", "section": None}, token=token)
        check("quiz is graded by the server", status == 201 and "score" in result, (status, str(result)[:100]))
        status, prog = call("GET", "/api/me/progress", token=token)
        check("progress shows the attempt", status == 200 and len(prog.get("attempts", prog.get("points", []))) >= 1, (status, str(prog)[:100]))

status, ex = call("GET", "/api/me/export", token=token)
check("student can download their data", status == 200 and ex.get("profile", {}).get("email") == email, (status, str(ex)[:100]))
status, _ = call("GET", "/api/hod/cohort", token=token)
check("student cannot open the admin pages", status == 403, status)

status, _ = call("POST", "/api/auth/forgot", {"email": "nobody-" + email})
check("forgot-password answers the same for unknown emails", status == 204, status)
if mail_to:
    status, _ = call("POST", "/api/auth/forgot", {"email": mail_to})
    check(f"forgot-password request accepted for {mail_to}", status == 204, status)
    print(f"      -> Now open the inbox of {mail_to} (and its spam folder). A reset email should arrive within a minute.")
    print("         (The app sends it only if an account with that email exists.)")

status, c = call("GET", "/api/hod/cohort", token=atoken)
check("admin sees the department", status == 200 and any(s["email"] == email for s in c.get("students", [])), (status, str(c)[:100]))
status, _ = call("POST", "/api/auth/login", {"email": "faculty@jmit.local", "password": "ChangeMe-Dev-123"})
check("the practice admin password is NOT accepted", status == 401, "CHANGE IT: the default admin login still works")

status, _ = call("DELETE", "/api/me", {"password": password}, token=token)
check("the throw-away student is deleted again", status == 204, status)

print(f"\n{sum(results)} of {len(results)} checks passed.")
sys.exit(0 if all(results) else 1)
