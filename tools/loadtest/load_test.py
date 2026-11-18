#!/usr/bin/env python3
"""
Load test for a database that already holds many students (seed it with seed_h2.sql, see README section v8.3).

Students log in with accounts s1@load.local ... sN@load.local, open topics, take quizzes and send activity pings.
At the same time MENTORS open their mentee lists (m1..mK@load.local) and ADMINS refresh the department pages.
Prints p50/p95/max per request type. Uses only the standard library. Run it against a throw-away database.

Usage: python3 load_test.py BASE_URL ADMIN_EMAIL PASSWORD [students=500] [concurrency=50] [mentors=20] [admins=3]
All seeded accounts share PASSWORD.
"""
import json, random, statistics, sys, threading, time, urllib.request, urllib.error
from concurrent.futures import ThreadPoolExecutor

base, admin_email, pw = sys.argv[1].rstrip('/'), sys.argv[2], sys.argv[3]
N = int(sys.argv[4]) if len(sys.argv) > 4 else 500
CONC = int(sys.argv[5]) if len(sys.argv) > 5 else 50
MENTORS = int(sys.argv[6]) if len(sys.argv) > 6 else 20
ADMINS = int(sys.argv[7]) if len(sys.argv) > 7 else 3
PAGEQ = '?page=0&size=50' if '--paged' in sys.argv else ''  # v8.3 pages the student table
sys.argv = [a for a in sys.argv if a != '--paged']
lat, errors, lock = {}, {}, threading.Lock()


def call(name, method, path, body=None, token=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(base + path, data=data, method=method)
    if data is not None:
        req.add_header('Content-Type', 'application/json')
    if token:
        req.add_header('Authorization', 'Bearer ' + token)
    t0 = time.perf_counter()
    status, out = 0, None
    try:
        with urllib.request.urlopen(req, timeout=120) as r:
            status = r.status
            raw = r.read()
            out = json.loads(raw) if raw and 'json' in (r.headers.get('Content-Type') or '') else None
    except urllib.error.HTTPError as e:
        status = e.code
    except Exception:
        status = -1
    ms = (time.perf_counter() - t0) * 1000
    with lock:
        lat.setdefault(name, []).append(ms)
        if status >= 400 or status < 0:
            errors[name] = errors.get(name, 0) + 1
    return status, out


def login(email):
    s, r = call('login', 'POST', '/api/auth/login', {'email': email, 'password': pw})
    return r['token'] if s == 200 and r else None


def student(i):
    tok = login(f's{i + 1}@load.local')
    if not tok:
        return
    s, topics = call('topics', 'GET', '/api/topics', token=tok)
    for t in random.sample(topics or [], min(3, len(topics or []))):
        s, q = call('quiz', 'GET', f"/api/topics/{t['id']}/quiz?level=BEGINNER", token=tok)
        if s != 200 or not q:
            continue
        answers = [{'questionId': x['id'], 'selectedIndex': random.randrange(len(x['options']))} for x in q['questions']]
        call('submit', 'POST', f"/api/topics/{t['id']}/attempts", {'answers': answers, 'level': 'BEGINNER'}, tok)
        call('ping', 'POST', '/api/me/ping', token=tok)
    call('progress', 'GET', '/api/me/progress', token=tok)


stop = threading.Event()


def admin_loop():
    tok = login(admin_email)
    while not stop.is_set():
        call('admin-dept', 'GET', '/api/hod/cohort' + PAGEQ, token=tok)
        call('admin-mentors', 'GET', '/api/hod/mentors', token=tok)
        call('admin-pending', 'GET', '/api/hod/pending', token=tok)
        time.sleep(10)  # an admin looks at the page, thinks, refreshes


def mentor_loop(k):
    tok = login(f'm{k + 1}@load.local')
    while not stop.is_set():
        call('mentor-mentees', 'GET', '/api/faculty/cohort', token=tok)
        time.sleep(20)  # a mentor checks their list now and then


t0 = time.time()
side = [threading.Thread(target=admin_loop) for _ in range(ADMINS)] + \
       [threading.Thread(target=mentor_loop, args=(k,)) for k in range(MENTORS)]
for t in side:
    t.start()
with ThreadPoolExecutor(CONC) as ex:
    list(ex.map(student, range(N)))
stop.set()
for t in side:
    t.join()
total = time.time() - t0
print(f'{N} students ({CONC} at once), {MENTORS} mentors and {ADMINS} admins refreshing: total {total:.1f}s')
print(f'{"request":<16}{"count":>7}{"p50 ms":>9}{"p95 ms":>9}{"max ms":>9}{"errors":>8}')
for k, v in sorted(lat.items()):
    v.sort()
    print(f'{k:<16}{len(v):>7}{statistics.median(v):>9.0f}{v[max(0, int(len(v) * .95) - 1)]:>9.0f}{v[-1]:>9.0f}{errors.get(k, 0):>8}')
