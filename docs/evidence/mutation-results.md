# Mutation check of the access-control tests

Test classes run for every fault: AccessControlMatrixTest, SecurityNegativeTest, DepartmentIsolationTest.
Unchanged code: PASS in 42 s.

Faults injected: 28; caught (KILLED): 24; not caught (SURVIVED): 4; did not compile (INVALID): 0.

| ID | Layer | Fault injected | Result | Tests that failed (first 3) |
|---|---|---|---|---|
| U1 | URL rule | HOD URLs open to every logged-in user | KILLED | AccessControlMatrixTest.everyEndpointFollowsTheAccessRuleForEveryKindOfCaller; DepartmentIsolationTest.departmentAdminsAreNominatedBySuperAdminOrTheirOwnHodNeverAcrossDepartments; SecurityNegativeTest.deletedAndDemotedAccountsLoseAccessImmediately |
| U2 | URL rule | HOD URLs also admit mentors | KILLED | AccessControlMatrixTest.everyEndpointFollowsTheAccessRuleForEveryKindOfCaller; DepartmentIsolationTest.departmentAdminsAreNominatedBySuperAdminOrTheirOwnHodNeverAcrossDepartments; SecurityNegativeTest.deletedAndDemotedAccountsLoseAccessImmediately |
| U3 | URL rule | HOD URLs wrongly refuse the department head (VIEWER) | KILLED | DepartmentIsolationTest.departmentAdminsAreNominatedBySuperAdminOrTheirOwnHodNeverAcrossDepartments; DepartmentIsolationTest.departmentsKeepEachHodsDataApartAndTopicsAreSharedOrPerDepartment; DepartmentIsolationTest.placementsAreRecordedAndSeenOnlyWithinScopeAndStudentsSeeOnlyTheirOwn |
| U4 | URL rule | Creating notices open to every logged-in user | KILLED | AccessControlMatrixTest.everyEndpointFollowsTheAccessRuleForEveryKindOfCaller |
| U5 | URL rule | Editing notices open to every logged-in user | KILLED | AccessControlMatrixTest.everyEndpointFollowsTheAccessRuleForEveryKindOfCaller |
| U6 | URL rule | Deleting notices open to every logged-in user | KILLED | AccessControlMatrixTest.everyEndpointFollowsTheAccessRuleForEveryKindOfCaller |
| U7 | URL rule | Coding-pack staff URLs open to every logged-in user | KILLED | AccessControlMatrixTest.everyEndpointFollowsTheAccessRuleForEveryKindOfCaller |
| U8 | URL rule | Mentor URLs also admit students | KILLED | AccessControlMatrixTest.everyEndpointFollowsTheAccessRuleForEveryKindOfCaller |
| U9 | URL rule | All /api URLs open without login | KILLED | AccessControlMatrixTest.everyEndpointFollowsTheAccessRuleForEveryKindOfCaller; SecurityNegativeTest.deletedAndDemotedAccountsLoseAccessImmediately; SecurityNegativeTest.invalidTokensAreRefused |
| A1 | authentication | Every authenticated user is given the HOD role | KILLED | AccessControlMatrixTest.everyEndpointFollowsTheAccessRuleForEveryKindOfCaller; DepartmentIsolationTest.departmentAdminsAreNominatedBySuperAdminOrTheirOwnHodNeverAcrossDepartments; SecurityNegativeTest.deletedAndDemotedAccountsLoseAccessImmediately |
| O1 | object rule | Anyone may manage departments (admin check removed) | KILLED | AccessControlMatrixTest.everyEndpointFollowsTheAccessRuleForEveryKindOfCaller; DepartmentIsolationTest.departmentsKeepEachHodsDataApartAndTopicsAreSharedOrPerDepartment |
| O2 | object rule | Anyone may move people between departments | KILLED | AccessControlMatrixTest.everyEndpointFollowsTheAccessRuleForEveryKindOfCaller; DepartmentIsolationTest.departmentsKeepEachHodsDataApartAndTopicsAreSharedOrPerDepartment; SecurityNegativeTest.askingForAnotherDepartmentDoesNotWidenANonAdminsView |
| O3 | object rule | Mentor may remove any student (own-mentee check removed) | SURVIVED | - |
| O4 | object rule | Mentor may reset any student's password (own-mentee check removed) | KILLED | SecurityNegativeTest.aMentorCannotTouchAnotherMentorsMentee |
| O5 | object rule | Mentor may read or delete any student (own-mentee check removed) | KILLED | SecurityNegativeTest.aMentorCannotTouchAnotherMentorsMentee; SecurityNegativeTest.askingForAnotherDepartmentDoesNotWidenANonAdminsView; SecurityNegativeTest.invalidTokensAreRefused |
| O6 | object rule | Mentor may open any student's insight page | KILLED | SecurityNegativeTest.aMentorCannotTouchAnotherMentorsMentee; SecurityNegativeTest.peopleInAnotherDepartmentAreInvisibleAndUntouchable |
| O7 | object rule | Mentor may nudge any student | KILLED | SecurityNegativeTest.aMentorCannotTouchAnotherMentorsMentee |
| O8 | object rule | Department isolation removed (everyone sees every department) | KILLED | DepartmentIsolationTest.departmentAdminsAreNominatedBySuperAdminOrTheirOwnHodNeverAcrossDepartments; DepartmentIsolationTest.departmentsKeepEachHodsDataApartAndTopicsAreSharedOrPerDepartment; SecurityNegativeTest.askingForAnotherDepartmentDoesNotWidenANonAdminsView |
| O9 | object rule | Department head may reset another head's password | SURVIVED | - |
| O10 | object rule | Department head may create another head | KILLED | SecurityNegativeTest.lowerRolesCannotCreateOrResetTheRolesAboveThem |
| O11 | object rule | A non-admin may widen the cohort view with ?departmentId= (JSON and CSV) | KILLED | SecurityNegativeTest.askingForAnotherDepartmentDoesNotWidenANonAdminsView |
| O12 | object rule | Cohort view of another department's mentor allowed | KILLED | SecurityNegativeTest.askingForAnotherDepartmentDoesNotWidenANonAdminsView |
| O13 | object rule | Department head may manage other heads | SURVIVED | - |
| O14 | object rule | Mentor may record placements for any student | KILLED | DepartmentIsolationTest.placementsAreRecordedAndSeenOnlyWithinScopeAndStudentsSeeOnlyTheirOwn |
| L1 | lockout | Lockout threshold raised from 5 to 500 | KILLED | SecurityNegativeTest.repeatedWrongPasswordsLockTheEmailAndTheLockIsAudited |
| L2 | lockout | Lock lasts zero time | KILLED | SecurityNegativeTest.repeatedWrongPasswordsLockTheEmailAndTheLockIsAudited |
| D1 | audit | Lockout no longer written to the audit trail | KILLED | SecurityNegativeTest.repeatedWrongPasswordsLockTheEmailAndTheLockIsAudited |
| D2 | audit | Mentee removal no longer audited | SURVIVED | - |
