# Contribution Record

| Member | Name | Area | Source code | Tests (invocations) | Group deliverable |
|---|---|---|---|---|---|
| 1 | Mohamed Miloud Askri | Student ID and course code validation | `Validator.java` | `ValidationTest`: 28 | **Parameterized tests** (ID and code partitions), exception assertions |
| 2 | Albaraa Baroudy | Enrollment eligibility and prerequisites | `RegistrationSystem.checkEligibility()`, `Eligibility.java` | `EligibilityTest`: 15 | **Enrollment decision table** (R1–R6), **control-flow graph + basis paths** (P1–P4) |
| 3 | Samir Maghrabi | Course capacity and duplicate enrollment | `Course` capacity methods, duplicate check in `enroll()` | `CapacityAndDuplicateTest`: 8 | **Regression test** (capacity off-by-one, fail → fix → pass) |
| 4 | MHD Ali Al Tabaa | Course withdrawal | `RegistrationSystem.withdraw()` | `WithdrawalTest`: 7 | Withdrawal state checks, README run instructions |
| 5 | Soliman Sabawi (team leader) | Waitlist and promotion | `Course` waitlist methods, `enroll()` waitlist branch, `leaveWaitlist()`, `promoteNext()` | `WaitlistTest`: 10, `SharedModelTest`: 9 | Shared model design, integration, coverage report, defect-detection check, final package |

**Total: 77 JUnit test invocations** (the assignment asks for at least 20, with at least 4 per member).

Every member presents one of their own tests (see `PRESENTATION.md`).

> Before submitting: check that each row matches what each member actually did.
