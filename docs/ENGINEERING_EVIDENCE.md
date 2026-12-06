# Engineering evidence: access control and performance

This document accompanies three new test classes and the evidence files they generate. It is written so that
each file, and the architecture it tests, can be explained on its own (for a paper, a viva or a CV).
**Scope: engineering evidence only.** Nothing here measures whether students become better prepared or whether the
readiness score is valid; that needs data this repository does not hold.

## 1. Architecture the tests exercise

```
 Browser (React 18)
        │  HTTPS, Authorization: Bearer <JWT>
        ▼
 Spring Security filter chain
   ├─ JwtAuthFilter      reads the token, loads the user from the DATABASE on every request
   │                     (token carries only the user id, so a deleted or demoted user loses access at once)
   └─ SecurityConfig     URL rules: who may reach which path pattern  → 401 (no login) / 403 (wrong role)
        ▼
 92 REST endpoints in 17 controllers (web/)           ← thin: parse request, call a service
        ▼
 Services (service/)                                  ← business rules and the finer access checks
   ├─ DepartmentScope    "which department may this caller see?"  → 404 for other departments' objects
   ├─ MentorService      own-mentee checks (ownMentee), who may manage whom (mayManage)
   ├─ AuditService       writes an audit line with the actor taken from the login
   └─ LoginAttemptService  5 wrong passwords → email locked 15 min (429)
        ▼
 Repositories (Spring Data JPA) → database (MySQL in production, H2 in tests)
```

**Three layers of access control**, which is what the tests separate:

1. *Authentication* (JwtAuthFilter): is there a valid, unexpired, correctly signed token for a user who still exists?
2. *URL rule* (SecurityConfig): is this role allowed on this path pattern at all?
3. *Object rule* (services): even for an allowed URL, is this particular record in the caller's department / own mentee list?

Role names in the code differ from everyday use: `Role.HOD` is the **college administrator**, `Role.VIEWER` is the
**department head**, `Role.FACULTY` is a **mentor**. Only STUDENT and FACULTY are stored; head/viewer are flags on a FACULTY row.

## 2. Files added

| File | Purpose |
|---|---|
| `backend/src/test/java/com/jmit/preplacement/AccessControlMatrixTest.java` | Layer 2 (and the service-level admin-only checks). Reads the **registered endpoint list from Spring** (so a new endpoint fails the test until it is added), sends one request per endpoint as each of five callers, compares the status with an independently written statement of the rule, and writes `access-control-matrix.csv`. Asserts exactly 92 endpoints. |
| `backend/src/test/java/com/jmit/preplacement/SecurityNegativeTest.java` | Layers 1 and 3 with real data (two departments, two mentors in one of them, students, admin). 8 tests: invalid tokens, deleted/demoted accounts, another mentor's mentee, cross-department access, `?departmentId=` manipulation (JSON and CSV), privilege escalation, brute-force lockout, audit completeness. |
| `backend/src/test/java/com/jmit/preplacement/LoadBenchmarkTest.java` | Repeatable load benchmark over real HTTP (embedded Tomcat). **Skipped unless `-Dbenchmark=true`**, so normal builds are unaffected. Writes `benchmark-results.json/.md` with the environment recorded. |
| `docs/evidence/access-control-matrix.csv` / `.md` | The generated matrix from one run (92 endpoints × 5 callers). |
| `backend/src/test/java/com/jmit/preplacement/CohortSingleFlightTest.java` | Proves that when the cached department numbers expire and 8 requests arrive together, the expensive query runs once, not 8 times. Fails (8 instead of 1) if the lock is removed. |
| `docs/evidence/bench-*.json` | Benchmark output (see section 5 for which file is which). |
| `docs/ENGINEERING_EVIDENCE.md` | This file. |

One production change: `CohortService` now lets only one request recompute an expired department cache entry while the others wait (single-flight). Nothing else in production code was changed.

## 3. How to run

```
cd backend
mvn test                                   # all tests (112 tests, 1 skipped = the benchmark)
mvn test -Dtest=AccessControlMatrixTest    # writes target/access-control-matrix.csv
mvn test -Dtest=LoadBenchmarkTest -Dbenchmark=true -Dbenchmark.students=200 -Dbenchmark.runs=5 -Dbenchmark.requests=600
```

## 4. What the access tests show (observed in this run)

- All 92 endpoints behave as the intended rule says for all five callers: anonymous → 401 on every protected endpoint;
  a role excluded by the URL rule → 403; an admitted role is never answered 401/403.
- Three endpoints are admitted by URL but reserved to the administrator inside the service, and refuse the department
  head with 403: delete department, move a person to another department, read the audit trail.
- Negative tests (8) pass: garbage, tampered, wrong-key, unsigned, expired and unknown-user tokens → 401; a deleted student's and a
  demoted head's existing tokens stop working on the next request; a mentor gets 404 on another mentor's mentee (detail, nudge,
  password reset, delete) and does not see them in the cohort; people in another department are invisible (404) for heads and mentors;
  `?departmentId=` does not widen a head's view (JSON or CSV); a head cannot create another head; five wrong passwords lock
  the email (also for unknown emails, so existence is not revealed) and write a `login.locked` audit line; reset, export, delete
  and department creation each write an audit line with the actor.
- **Test sensitivity check.** Removing the own-mentee condition in `MentorService.ownMentee` (temporarily, then restored) made three of the
  negative tests fail, so they do detect that fault.

## 5. What the benchmark shows (observed in this run)

Environment: 2 vCPU Intel Xeon 2.1 GHz sandbox, Linux, OpenJDK 21, 1.5 GB heap, **H2 in-memory**, the load generator running on the
same 2 cores as the server. Five runs per level; figures are medians across runs. Workload mix: 35% dashboard, 20% topic list,
10% topic page, 15% quiz fetch + attempt submit (a write), 10% mentor cohort, 5% admin department view, 5% login. Zero errors in every run.

**Important: the department-view cache.** Production caches the whole-department numbers for 10 seconds (`app.cohort.cache-seconds=10`).
The test profile turns the cache off (0). The first benchmark runs used the test default and so measured the uncached worst case.
`-Dbenchmark.cache=10` runs the production setting. Both are reported; the cache setting is recorded in every result file.

| students | cache | threads | throughput req/s (median, min-max) | p50 ms | p95 ms | p99 ms |
|---|---|---|---|---|---|---|
| 200 | off | 1 | 87 (75-96) | 4.7 | 68.4 | 82.4 |
| 200 | off | 10 | 74 (69-87) | 18.9 | 571 | 2,650 |
| 200 | off | 50 | 77 (66-139) | 111.4 | 4,586 | 6,960 |
| 200 | 10 s (production) | 1 | 121 (78-146) | 4.3 | 27.8 | 70.2 |
| 200 | 10 s (production) | 10 | 216 (195-246) | 12.5 | 190.9 | 628 |
| 200 | 10 s (production) | 50 | 179 (151-220) | 70.4 | 1,413 | 2,231 |
| 3,000 | off | 10 | 13 (10-20) | 26.6 | 5,210 | 20,386 |
| 3,000 | 10 s (production) | 1 | 83 (59-105) | 6.6 | 24.9 | 71.1 |
| 3,000 | 10 s (production) | 10 | 165 (147-193) | 24.0 | 293 | 693 |
| 3,000 | 10 s (production) | 50 | 146 (106-183) | 114.1 | 1,415 | 1,599 |

(The 200-student cache-off rows are from the later repeat run; the first run of that setting, 73/54/55 req/s, is in
`bench-200-cache0-run1.json`. Machine-to-machine and run-to-run variation here is about 15 to 20%, so differences smaller than that are noise.)

**Department view (200 students, 10 threads).** Median 1,459 ms with the cache off, 7.5 ms with the production cache. At 3,000 students
the throughput at 10 threads rises from 13 to 165 req/s with the cache and p99 falls from 20.4 s to 0.69 s.

**Single-flight change.** With the cache on, a burst of requests right after an entry expires used to recompute the department view
once per request. After the change the department view's p95 at 10 threads fell from 898 ms to 339 ms and at 50 threads from 1,933 ms to 917 ms
(200 students). Overall throughput did not change beyond run-to-run noise (254 before, 216 after at 10 threads). Report it as a tail-latency
improvement for the department view, not as a throughput gain. Files: `bench-200-cache10-before-singleflight.json` and `bench-200-cache10.json`.

**What is still slow: login.** Each login costs about 65 ms of CPU for password hashing (deliberately slow), and queues under concurrency:
median 0.5 s at 10 threads and 1.4 to 1.8 s at 50. Student pages and the quiz round trip stay in single-digit to low tens of ms at 10 threads.

**Reading these honestly.**
- The production cache already removes most of the department-view problem; the earlier uncached numbers described the worst case, not the deployed behaviour.
- Throughput still stops rising with more threads on 2 cores, and the load generator shares those cores, so absolute numbers are pessimistic.
- H2 is not MySQL, so none of this says anything about the production database. A run on separate machines with MySQL is still needed before any capacity claim.
- This load is back-to-back with no think time, which is far from about 200 students using the platform casually.

## 6. Limits and what remains

- Matrix covers URL rules and the three service-level admin checks observable with an empty body. Other service-level rules
  (for example own-mentee, department scope) are covered by `SecurityNegativeTest` for the main paths, not for every endpoint.
- Not covered: token revocation list/logout (tokens are stateless and live until expiry; only account deletion or demotion revokes
  effectively), rate limiting beyond login, frontend tests, penetration testing.
- Open issue found while reading the code: `/api/hod/**` is admitted for the department head by URL, and the comments in the code
  about the head being "look but not change" do not match the behaviour (the head creates mentors and notices). Align the comments or the rule.
- Not done: a MySQL benchmark on separate machines; faster login (for example fewer logins through longer-lived refresh); caching the mentor view.
