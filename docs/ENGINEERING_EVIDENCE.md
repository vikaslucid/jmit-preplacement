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
| `docs/evidence/bench-200.*`, `bench-3000.*` | Benchmark output for 200 and 3,000 seeded students. |
| `docs/ENGINEERING_EVIDENCE.md` | This file. |

No production code was changed.

## 3. How to run

```
cd backend
mvn test                                   # all tests, including the matrix and negative tests (111 tests, 1 skipped = benchmark)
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
same 2 cores as the server. Five runs per level; the figures are medians across runs. Workload mix: 35% dashboard, 20% topic list,
10% topic page, 15% quiz fetch + attempt submit (a write), 10% mentor cohort, 5% admin department view, 5% login.
Zero errors in every run.

| students | threads | throughput req/s (median, min–max) | p50 ms | p95 ms | p99 ms |
|---|---|---|---|---|---|
| 200 | 1 | 73 (57–77) | 4.1 | 87.9 | 129.6 |
| 200 | 10 | 54 (46–62) | 17.3 | 784.5 | 4,236 |
| 200 | 50 | 55 (49–76) | 142.0 | 5,202 | 10,616 |
| 3,000 | 1 | 22 (18–26) | 5.3 | 89.5 | 865 |
| 3,000 | 10 | 13 (10–20) | 26.6 | 5,210 | 20,386 |
| 3,000 | 50 | 25 (21–49) | 153.5 | 5,370 | 13,310 |

Per request kind (200 students, one thread): dashboard p50 4 ms, topic list 3 ms, quiz fetch 3 ms, attempt submit 8 ms,
mentor cohort 14 ms, **admin department view 107 ms, login 83 ms**. With 10 threads the department view rises to a 2.3 s median
and login to 0.44 s; with 3,000 students the single-thread department view is 778 ms (consistent with the 871 ms in the paper).

**Reading these honestly.**
- Ordinary student requests are cheap (single-digit ms). The two expensive operations are the **department-wide view**
  (recomputes readiness for every student) and **login** (password hashing, deliberately slow). Under concurrency these queue on the CPU.
- Throughput does not rise with more threads here: on 2 cores the CPU-bound operations dominate and tail latency grows sharply.
  This is a **weakness to report**, not a pass. It is not evidence that the system supports 50 concurrent heavy users.
- The load generator shares the CPU with the server, so absolute numbers are pessimistic; H2 is not MySQL, so they say nothing about
  the production database. A run on separate machines with MySQL is still needed before any capacity claim.
- The deployment this describes (about 200 students, mostly light use) is far from this synthetic worst case in which every request
  is back-to-back with no think time.

## 6. Limits and what remains

- Matrix covers URL rules and the three service-level admin checks observable with an empty body. Other service-level rules
  (for example own-mentee, department scope) are covered by `SecurityNegativeTest` for the main paths, not for every endpoint.
- Not covered: token revocation list/logout (tokens are stateless and live until expiry; only account deletion or demotion revokes
  effectively), rate limiting beyond login, frontend tests, penetration testing.
- Open issue found while reading the code: `/api/hod/**` is admitted for the department head by URL, and the comments in the code
  about the head being "look but not change" do not match the behaviour (the head creates mentors and notices). Align the comments or the rule.
- Candidate fix suggested by the benchmark (not implemented): cache or incrementally maintain the department view; the existing
  per-department cohort cache is the place to start.
