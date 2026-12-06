# Mutation check of the access-control tests

Test classes run for every fault: AccessControlMatrixTest, SecurityNegativeTest, DepartmentIsolationTest.
Unchanged code: PASS in 31 s.

Faults injected: 2; caught (KILLED): 2; not caught (SURVIVED): 0; did not compile (INVALID): 0.

| ID | Layer | Fault injected | Result | Tests that failed (first 3) |
|---|---|---|---|---|
| O9 | object rule | Department head may reset another head's password | KILLED | SecurityNegativeTest.aDepartmentHeadCannotResetAnotherHeadInTheSameDepartment |
| D2 | audit | Mentee removal no longer audited | KILLED | SecurityNegativeTest.removingAMenteeIsAudited |
