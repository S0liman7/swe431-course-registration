# Test Design: Course Registration System

SWE431 Software Testing and Validation, JUnit 5 Group Project

---

## 1. System under test

A small course registration system in Java (`src/main/java/com/swe431/registration`).

| Class | Responsibility |
|---|---|
| `Validator` | Format rules for student IDs and course codes |
| `Student` | ID, name, completed courses, hold flag, credit load, enrolled courses |
| `Course` | Code, credits, capacity, prerequisites, enrolled list, FIFO waitlist (limit 3 by default) |
| `RegistrationSystem` | `checkEligibility`, `enroll`, `withdraw`, `leaveWaitlist`, `promoteNext` |
| `Eligibility` / `EnrollResult` | Result values returned by the system |

### Business rules (the specification our expected results come from)

| ID | Rule |
|---|---|
| V1 | A student ID is **exactly 8 ASCII digits**. No trimming. |
| V2 | A course code is **2–4 uppercase letters followed by exactly 3 digits** (`CE302`, `SWE431`, `MATH260`). |
| E1 | A student with an **administrative hold** cannot enroll. |
| E2 | Every **prerequisite** must be completed. |
| E3 | Current credit load + course credits must be **≤ 30**. |
| E4 | Checks run in the order E1 → E2 → E3, and the first failure is reported. |
| C1 | A course never has more enrolled students than its **capacity** (capacity ≥ 1). |
| C2 | Enrolling in the same course **twice** throws `IllegalStateException`. |
| W1 | Only an **enrolled** student can withdraw. Withdrawal frees the seat and returns the credits. |
| W2 | A waitlisted student must use `leaveWaitlist()`, not `withdraw()`. |
| L1 | If the course is full, an eligible student goes to the **end of the waitlist** (no credits charged yet). |
| L2 | The waitlist is **FIFO** with a limit of **3**. A 4th student gets `REJECTED_WAITLIST_FULL`. |
| L3 | A student cannot be on the same waitlist twice. |
| L4 | When a seat frees, the **first eligible** student is promoted and removed from the waitlist. Students who are no longer eligible are removed. |

### Error-handling convention

| Situation | Behaviour |
|---|---|
| Malformed ID or code | `IllegalArgumentException` |
| Well-formed but unknown ID or code | `NoSuchElementException` |
| Request that conflicts with the current state (enroll twice, withdraw when not enrolled) | `IllegalStateException` |
| Business-rule outcome (hold, prerequisite, credit limit, full) | returned as an `EnrollResult` value |

---

## 2. Test strategy

| Technique | Where it is used |
|---|---|
| **Equivalence partitioning** | Valid and invalid classes of IDs and codes (Area 1), eligible and ineligible students (Area 2) |
| **Boundary value analysis** | 7/8/9 digits, 1/2/4/5 letters, 30 vs 31 credits, capacity 0/1/full/full+1, waitlist 3/4, empty waitlist |
| **Decision table** | The enrollment decision, rules R1–R6 (Area 2) |
| **Basis path testing** | Control-flow graph of `checkEligibility()`, paths P1–P4 (Area 2) |
| **State checks** | After every action we assert seat count, waitlist order and position, credit load and the student's course list, not only the return value |
| **Exception assertions** | `assertThrows` for every rejected request, plus a check that the state did **not** change |
| **Regression test** | Capacity off-by-one defect (Area 3) |
| **Defect-detection check** | 8 defects injected by hand: every one is caught (section 9) |

### Assignment requirements: where each one is satisfied

| Requirement | Where |
|---|---|
| ≥ 20 JUnit test invocations | **77** invocations (section 10) |
| ≥ 4 per member | Member 1: 28, Member 2: 15, Member 3: 8, Member 4: 7, Member 5: 10 (+9 shared) |
| Valid, invalid and boundary inputs | Every test table below has a *Type* column |
| Parameterized test | `ValidationTest.studentIdFormat`, `courseCodeFormat`, `nullOrEmpty…`; `EligibilityTest.enrollmentDecisionTable`; `CapacityAndDuplicateTest.capacityBelowOneIsRejected` |
| Exception assertion | `ValidationTest.invalidStudentIdIsRejectedAtConstruction` and 10+ others |
| Enrollment decision table | Section 4.1, `EligibilityTest.enrollmentDecisionTable` |
| CFG + basis paths mapped to tests | Section 4.2, `EligibilityTest.basisPathP1…P4` |
| Regression test (fail → fix → pass, kept in suite) | Section 8, `CapacityAndDuplicateTest.regressionStudentBeyondCapacityIsNotEnrolled` |

---

## 3. Area 1: Student ID and course code validation (Member 1)

File: `src/test/java/com/swe431/registration/ValidationTest.java`

### 3.1 Student ID partitions (parameterized: `studentIdFormat`)

| Input | Expected | Type | Why this input |
|---|---|---|---|
| `20231234` | valid | Valid | Typical ID |
| `00000000` | valid | Boundary | Lowest 8-digit value (leading zeros must be allowed) |
| `99999999` | valid | Boundary | Highest 8-digit value |
| `2023123` | invalid | Boundary | 7 digits, one **below** the length boundary |
| `202312345` | invalid | Boundary | 9 digits, one **above** the length boundary |
| `2023123A` | invalid | Invalid | Right length, wrong character class (letter) |
| `2023-123` | invalid | Invalid | Right length, wrong character class (symbol) |
| `" 20231234"`, `"20231234 "` | invalid | Invalid | Rule V1 says no trimming |
| `null`, `""` | invalid | Invalid | `nullOrEmptyStudentIdIsInvalid` (`@NullAndEmptySource`) |
| Arabic-Indic `٢٠٢٣١٢٣٤` | invalid | Invalid | 8 "digits" that are not ASCII. Java's `\d` matches only 0–9, so the rule holds |

### 3.2 Course code partitions (parameterized: `courseCodeFormat`)

| Input | Expected | Type | Why this input |
|---|---|---|---|
| `CE302` | valid | Boundary | 2 letters, the lower letter boundary |
| `SWE431` | valid | Valid | Typical |
| `MATH260` | valid | Boundary | 4 letters, the upper letter boundary |
| `S431` | invalid | Boundary | 1 letter, below the lower boundary |
| `MATHS260` | invalid | Boundary | 5 letters, above the upper boundary |
| `SWE43` / `SWE4310` | invalid | Boundary | 2 and 4 digits (exactly 3 required) |
| `swe431` | invalid | Invalid | Lowercase |
| `SWE 431` | invalid | Invalid | Space inside |
| `431SWE` | invalid | Invalid | Wrong order |
| `null`, `""` | invalid | Invalid | `nullOrEmptyCourseCodeIsInvalid` |

### 3.3 Exceptions and system state

| Test | Input | Expected | Type |
|---|---|---|---|
| `invalidStudentIdIsRejectedAtConstruction` | `new Student("1234", …)` | `IllegalArgumentException`, and the message names `1234` | Invalid |
| `invalidCourseCodeIsRejectedAtConstruction` | `new Course("swe431", …)` | `IllegalArgumentException` | Invalid |
| `enrollWithMalformedCourseCodeThrowsAndChangesNothing` | `enroll("20231234", "SWE-431")` | `IllegalArgumentException`; 0 seats taken, 0 credits | Invalid + state |
| `wellFormedButUnknownStudentIdThrowsNoSuchElement` | `enroll("99999999", "SWE431")` | `NoSuchElementException` (the ID is *unknown*, not *malformed*) | Invalid |

---

## 4. Area 2: Enrollment eligibility and prerequisites (Member 2)

File: `src/test/java/com/swe431/registration/EligibilityTest.java`

### 4.1 Enrollment decision table

Conditions are checked from top to bottom. `–` = don't care, because the result is already decided by an earlier row. In the test, don't-care cells are filled with the **passing** value, so each rule is decided by exactly one condition.

| Condition | R1 | R2 | R3 | R4 | R5 | R6 |
|---|:-:|:-:|:-:|:-:|:-:|:-:|
| C1 Student has a hold | **Y** | N | N | N | N | N |
| C2 All prerequisites completed | – | **N** | Y | Y | Y | Y |
| C3 Credit load + 6 ≤ 30 | – | – | **N** | Y | Y | Y |
| C4 Free seat | – | – | – | **Y** | **N** | **N** |
| C5 Waitlist has room | – | – | – | – | **Y** | **N** |
| **Action** | REJECTED_HOLD | REJECTED_PREREQUISITE | REJECTED_CREDIT_LIMIT | ENROLLED | WAITLISTED | REJECTED_WAITLIST_FULL |
| Test data (load) | 0 | 0 | 25 (→31) | 24 (→30) | 24 | 24 |

With 5 conditions there are 2⁵ = 32 combinations. Because the checks run in a fixed order, the don't-cares collapse them into **6 rules**, and each rule is one invocation of the parameterized test `enrollmentDecisionTable`.

Every invocation also checks the state: the student holds a seat **only** for ENROLLED, is on the waitlist **only** for WAITLISTED, and the credit load grows **only** for ENROLLED.

### 4.2 Control-flow graph and basis paths: `checkEligibility()`

```java
public Eligibility checkEligibility(Student student, Course course) {
    if (student.hasHold()) {                                              // D1  (node 1)
        return Eligibility.HOLD;                                          //     (node 2)
    }
    if (!student.hasCompletedAll(course.getPrerequisites())) {            // D2  (node 3)
        return Eligibility.MISSING_PREREQUISITE;                          //     (node 4)
    }
    if (student.getCreditLoad() + course.getCredits() > MAX_CREDITS) {    // D3  (node 5)
        return Eligibility.CREDIT_LIMIT_EXCEEDED;                         //     (node 6)
    }
    return Eligibility.ELIGIBLE;                                          //     (node 7)
}                                                                         // exit (node 8)
```

![Control-flow graph of checkEligibility](images/cfg-checkEligibility.png)

**Cyclomatic complexity:**
- V(G) = E − N + 2 = 10 − 8 + 2 = **4**
- V(G) = number of decisions + 1 = 3 + 1 = **4**

So there are **4 independent basis paths**. All 4 are feasible:

| Path | Nodes | Decisions | Test | Input | Expected |
|---|---|---|---|---|---|
| P1 | 1 → 2 → 8 | D1 = T | `basisPathP1Hold` | hold = true | HOLD |
| P2 | 1 → 3 → 4 → 8 | D1 = F, D2 = T | `basisPathP2MissingPrerequisite` | SWE332 not completed | MISSING_PREREQUISITE |
| P3 | 1 → 3 → 5 → 6 → 8 | D1 = F, D2 = F, D3 = T | `basisPathP3CreditLimitExceeded` | load 25 + 6 = 31 | CREDIT_LIMIT_EXCEEDED |
| P4 | 1 → 3 → 5 → 7 → 8 | D1 = F, D2 = F, D3 = F | `basisPathP4Eligible` | all checks pass | ELIGIBLE |

Each path also matches a decision-table rule: P1 = R1, P2 = R2, P3 = R3, P4 = R4.

### 4.3 Boundary and priority tests

| Test | Input | Expected | Type | Why |
|---|---|---|---|---|
| `exactlyAtCreditLimitIsEligible` | 24 + 6 = **30** | ELIGIBLE | Boundary (on) | Catches `>=` written instead of `>` |
| `basisPathP3CreditLimitExceeded` | 25 + 6 = **31** | CREDIT_LIMIT_EXCEEDED | Boundary (just above) | Smallest failing value |
| `courseWithNoPrerequisitesIsOpenToEveryone` | empty prerequisite set | ELIGIBLE | Boundary (empty) | `containsAll(empty)` must be true |
| `partiallyCompletedPrerequisitesAreNotEnough` | 1 of 2 completed | MISSING_PREREQUISITE | Invalid | Catches "any" written instead of "all" |
| `holdIsCheckedFirst` | hold + no prereqs + 30 credits | HOLD | Priority | Rule E4: first failure wins |
| `prerequisitesAreCheckedBeforeCreditLimit` | no prereqs + 30 credits | MISSING_PREREQUISITE | Priority | Rule E4 |

---

## 5. Area 3: Course capacity and duplicate enrollment (Member 3)

File: `src/test/java/com/swe431/registration/CapacityAndDuplicateTest.java`. SWE431 has capacity 2.

| Test | Steps | Expected | Type | Why |
|---|---|---|---|---|
| `firstEnrollmentTakesOneSeat` | 1 student enrolls | ENROLLED; count 1, 1 seat left, 6 credits, SWE431 in the student's list | Valid + state | Normal case, checks every state change |
| `lastSeatCanBeTaken` | 2 students enroll | 2nd is ENROLLED; `isFull()`, 0 seats left | Boundary (= capacity) | The seat numbered *capacity* must still be usable |
| **`regressionStudentBeyondCapacityIsNotEnrolled`** | 3 students enroll | 3rd is WAITLISTED; count stays 2; 0 credits | Boundary (capacity + 1) | **Regression test**, see section 8 |
| `duplicateEnrollmentThrowsAndChangesNothing` | same student enrolls twice | `IllegalStateException`; count 1, credits 6 (not 12) | Invalid + state | Rule C2 |
| `sameStudentCanEnrollInDifferentCourses` | 1 student in SWE431 and CE302 | both ENROLLED; credits 11 | Valid | The duplicate check must be per course, not global |
| `capacityBelowOneIsRejected` (parameterized) | capacity 0, −1 | `IllegalArgumentException` | Boundary / Invalid | 0 is the first invalid value |
| `capacityOneIsFullAfterOneStudent` | capacity 1, 2 students | 1st ENROLLED, 2nd WAITLISTED | Boundary | Smallest valid capacity |

---

## 6. Area 4: Course withdrawal (Member 4)

File: `src/test/java/com/swe431/registration/WithdrawalTest.java`. In setup, Ali is enrolled in SWE431 (6 credits, capacity 2).

| Test | Steps | Expected | Type | Why |
|---|---|---|---|---|
| `withdrawalFreesTheSeat` | Ali withdraws | count 0, 2 seats free, Ali not enrolled | Valid + state | Rule W1 |
| `withdrawalUpdatesTheStudentRecord` | Ali withdraws | credit load 6 → 0; SWE431 removed from Ali's list | Valid + state | Both sides of the relationship must update |
| `withdrawWhenNotEnrolledThrows` | Busra (never enrolled) withdraws | `IllegalStateException`; Ali still enrolled | Invalid | Rule W1 |
| `withdrawingTwiceThrowsAndCreditsStayAtZero` | Ali withdraws twice | 2nd throws; credits stay **0, not −6** | Invalid + state | Catches double-subtraction bugs |
| `canEnrollAgainAfterWithdrawal` | withdraw, then enroll | ENROLLED; 6 credits; count 1 | Valid | No leftover state blocks re-enrollment |
| `waitlistedStudentCannotWithdraw` | Can is waitlisted and calls `withdraw` | `IllegalStateException`; Can still position 1 | Invalid + state | Rule W2 |
| `withdrawingFromOneCourseKeepsTheOther` | Ali in SWE431 + CE302, withdraws SWE431 | still in CE302; credits 11 → 5 | Valid + state | Withdrawal must only touch one course |

---

## 7. Area 5: Waitlist and promotion (Member 5)

File: `src/test/java/com/swe431/registration/WaitlistTest.java`. In setup, SWE431 (capacity 2, waitlist limit 3) is **full** with Ali and Busra. The class has `@Timeout(2)`: `promoteNext()` contains a loop, so a looping defect fails after 2 seconds instead of hanging the suite.

| Test | Steps | Expected | Type | Why |
|---|---|---|---|---|
| `fullCourseAddsStudentToWaitlist` | Can enrolls | WAITLISTED; enrolled still 2; Can at position 1; Can has 0 credits | Boundary (full + 1) | Rule L1 |
| `withdrawalPromotesFirstInLine` | Can, Deniz wait; Ali withdraws | Can promoted, enrolled, **no longer on the waitlist**; Deniz moves to position 1; Can has 6 credits | Valid + state | Rule L4. Catches `peek()` used instead of `poll()` |
| `emptyWaitlistLeavesSeatOpen` | Ali withdraws, nobody waiting | `Optional.empty()`; 1 seat free | Boundary (empty) | No promotion from an empty queue |
| `cannotJoinWaitlistTwice` | Can enrolls twice while the course is full | `IllegalStateException`; waitlist size 1 | Invalid + state | Rule L3 |
| `waitlistLimitBoundary` | Can, Deniz, Elif, then Fatma | 3 × WAITLISTED, then REJECTED_WAITLIST_FULL; size 3 | Boundary (3 / 4) | Rule L2 |
| `leavingWaitlistMovesOthersUp` | Can, Deniz, Elif; Deniz leaves | waitlist = [Can, Elif]; Elif at position 2; Deniz at −1 | Valid + state | Order is kept after removal |
| `leavingWaitlistWhenNotOnItThrows` | Can leaves without being on the waitlist | `IllegalStateException` | Invalid | |
| `promotionsFollowFifoOrder` | Can, Deniz, Elif; Ali then Busra withdraw | Can, then Deniz promoted; Elif left | Valid | FIFO over several promotions. Catches a LIFO queue |
| `ineligibleStudentIsSkippedDuringPromotion` | Can, Deniz wait; Can gets a hold; Ali withdraws | Deniz promoted; Can removed from the waitlist and not enrolled | Valid (advanced) | Eligibility is re-checked at promotion time |
| `noEligibleStudentLeavesSeatOpen` | Can waits, then goes to 28 credits (28 + 6 > 30); Ali withdraws | `Optional.empty()`; seat open; waitlist empty | Boundary | The loop ends cleanly when nobody qualifies |

---

## 8. Regression test

| | |
|---|---|
| Test | `CapacityAndDuplicateTest.regressionStudentBeyondCapacityIsNotEnrolled` (tag `regression`) |
| Defect | `Course.hasFreeSeat()` returned `enrolled.size() <= capacity` |
| Effect | A capacity-2 course accepted a 3rd student (count = 3) |
| With defect | **FAILS**: `expected: <WAITLISTED> but was: <ENROLLED>` |
| Fix | `enrolled.size() < capacity` (see `docs/regression/fix.diff`) |
| After fix | **PASSES**, and the test stays in the suite |

The step-by-step reproduction is in [`regression/README.md`](regression/README.md).

---

## 9. Defect-detection check (do the tests really catch bugs?)

We injected each defect below by hand, one at a time, ran the whole suite, then restored the correct code.

| # | Injected defect | Tests that failed | Caught by |
|---|---|---|---|
| 1 | Capacity off-by-one: `<=` instead of `<` | 16 | Regression test, `lastSeatCanBeTaken`, decision table R5/R6, waitlist tests |
| 2 | Credit limit `>=` instead of `>` | 4 | `exactlyAtCreditLimitIsEligible`, decision table R4–R6 |
| 3 | Duplicate-enrollment check removed | 1 | `duplicateEnrollmentThrowsAndChangesNothing` |
| 4 | `withdraw()` does not return the credits | 4 | `withdrawalUpdatesTheStudentRecord`, `withdrawingTwice…`, `canEnrollAgain…`, `withdrawingFromOneCourse…` |
| 5 | Waitlist made LIFO (`addFirst`) | 4 | `withdrawalPromotesFirstInLine`, `promotionsFollowFifoOrder`, `leavingWaitlistMovesOthersUp`, … |
| 6 | Eligibility not re-checked on promotion | 2 | `ineligibleStudentIsSkippedDuringPromotion`, `noEligibleStudentLeavesSeatOpen` |
| 7 | Student ID regex `\d{7,9}` instead of `\d{8}` | 2 | `studentIdFormat` [4] and [5] (the 7- and 9-digit boundaries) |
| 8 | Hold check disabled | 4 | `basisPathP1Hold`, decision table R1, `holdIsCheckedFirst`, `ineligibleStudentIsSkipped…` |

**Result: 8 of 8 injected defects were detected.** Defect 7 is caught *only* by the boundary values, which shows why boundary testing matters.

---

## 10. Test count summary

| Test class | Owner | Test invocations |
|---|---|---|
| `ValidationTest` | Member 1 | 28 |
| `EligibilityTest` | Member 2 | 15 |
| `CapacityAndDuplicateTest` | Member 3 | 8 |
| `WithdrawalTest` | Member 4 | 7 |
| `WaitlistTest` | Member 5 | 10 |
| `SharedModelTest` | Team leader (shared classes) | 9 |
| **Total** | | **77** |

A parameterized test counts once per invocation (for example `courseCodeFormat` = 10 invocations), which is how JUnit itself reports it.

The JUnit run results and the JaCoCo coverage report are generated with `mvn clean verify` (see the README) and saved in `docs/results/`.
