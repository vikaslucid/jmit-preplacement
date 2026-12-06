# Mutation check of the access-control tests

Test classes run for every fault: ApiIntegrationTest.
Unchanged code: PASS in 50 s.

Faults injected: 4; caught (KILLED): 2; not caught (SURVIVED): 2; did not compile (INVALID): 0.

| ID | Layer | Fault injected | Result | Tests that failed (first 3) |
|---|---|---|---|---|
| O3 | object rule | Mentor may remove any student (own-mentee check removed) | KILLED | ApiIntegrationTest.mentorsSeeOnlyTheirOwnMentees |
| O9 | object rule | Department head may reset another head's password | SURVIVED | - |
| O13 | object rule | Department head may manage other heads | KILLED | ApiIntegrationTest.onlyAdminManagesHodsAndNobodyDeletesTheAdminOrThemselves |
| D2 | audit | Mentee removal no longer audited | SURVIVED | - |
