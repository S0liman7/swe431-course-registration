# Presentation Plan (15 minutes, about 3 minutes each)

The assignment asks for: **each member explains one test they designed and why they chose it**, and **the complete JUnit suite is run during the presentation**.

---

## 1. Before the day (checklist)

- [ ] Code is on GitHub (see section 6)
- [ ] On the **presenting laptop**, run `mvn clean verify` once at home. Maven downloads JUnit and JaCoCo the first time, so this avoids needing internet in class.
- [ ] Results and coverage are copied into `docs/results/` (see README)
- [ ] IntelliJ is open on the project with the font enlarged (**View → Appearance → Presentation Mode**)
- [ ] Each member has read their own section of `docs/TEST_DESIGN.md` and can open their test file quickly
- [ ] Member 3 has practised the regression demo once (it takes about 1 minute)

---

## 2. Running order

| Time | Who | What is on screen |
|---|---|---|
| 0:00–1:00 | **Member 5 (leader)**: introduction | README team table → **run the full suite live** → `Tests run: 77, Failures: 0` |
| 1:00–3:30 | Member 1 | `ValidationTest.studentIdFormat` |
| 3:30–6:30 | Member 2 | Decision table + CFG in `TEST_DESIGN.md`, then `EligibilityTest` |
| 6:30–9:00 | Member 3 | **Live regression demo** (red → green) |
| 9:00–11:30 | Member 4 | `WithdrawalTest.withdrawingTwiceThrowsAndCreditsStayAtZero` |
| 11:30–14:00 | Member 5 | `WaitlistTest.withdrawalPromotesFirstInLine` |
| 14:00–15:00 | Member 5 | Coverage report + defect-detection table, then questions |

---

## 3. What each member says

### Member 5 (leader): introduction (1 minute)

- "We built a course registration system in Java and tested it with JUnit 5. Each of us owned one area."
- Show the team table in the README.
- **Run all tests**: right-click `src/test/java` → *Run 'All Tests'* (or `mvn test`).
- "77 test invocations, all green. Each of us will now explain one test we designed and why."

### Member 1: student ID and course code validation

**Test:** `ValidationTest.studentIdFormat` (parameterized)

**Say:**
1. "The rule is: a student ID is exactly 8 digits."
2. "I used **equivalence partitioning**: one valid class, and invalid classes for wrong length, letters, symbols and spaces."
3. "Then **boundary values** on the length: 7 digits is invalid, 8 is valid, 9 is invalid. Those three values are where off-by-one bugs hide."
4. "I wrote it as a **parameterized test**: one method, 9 cases, and each row carries the reason, so the JUnit report explains itself." Show the report names in the run window.
5. "We also tested Arabic-Indic digits. They look like 8 digits, but Java's `\d` only matches 0–9, so they are rejected."

**Why this test:** "When we changed the regex to accept 7 to 9 digits, only the 7- and 9-digit rows failed. Without boundary values, that bug would not be caught."

### Member 2: eligibility and prerequisites

**Test:** `EligibilityTest.enrollmentDecisionTable` plus the CFG

**Say:**
1. Show the decision table in `TEST_DESIGN.md` §4.1. "5 conditions give 32 combinations. Because the checks run in a fixed order, the don't-cares reduce them to **6 rules**, and each rule is one row of my parameterized test."
2. "I filled the don't-care cells with *passing* values, so each rule is decided by exactly one condition."
3. Show the CFG image (§4.2). "`checkEligibility` has 3 decisions, so V(G) = 3 + 1 = 4, which also equals E − N + 2 = 10 − 8 + 2. There are 4 basis paths, all feasible, and each has its own test: P1 to P4."
4. "Boundary: 24 + 6 = 30 credits is allowed, 25 + 6 = 31 is rejected."

**Why this test:** "Writing `>=` instead of `>` breaks 4 tests, including the exactly-30 boundary."

### Member 3: capacity and duplicate enrollment

**Test:** `CapacityAndDuplicateTest.regressionStudentBeyondCapacityIsNotEnrolled`

**Live demo:**
1. Open `Course.java`, line 102, and change `<` to `<=`.
2. Run `CapacityAndDuplicateTest`. It turns **red**: `expected: <WAITLISTED> but was: <ENROLLED>`.
3. "With this defect, a course with capacity 2 accepts a 3rd student."
4. Change it back to `<` and run again. It turns **green**.

**Say:** "This is our regression test. It failed with the defect present and passes after the fix. We keep it in the suite so the bug can never come back without the build failing."

### Member 4: withdrawal

**Test:** `WithdrawalTest.withdrawingTwiceThrowsAndCreditsStayAtZero`

**Say:**
1. "Ali withdraws from SWE431, then tries again."
2. "The 2nd withdrawal must throw `IllegalStateException`, which is an **exception assertion**."
3. "I also check the **state**: his credit load must be 0, not −6. If the code subtracted the credits before checking enrollment, the exception alone would not catch it."

**Why this test:** "It checks two things at once: the error and that nothing changed. A test that only checks the exception can miss corrupted data."

### Member 5 (leader): waitlist and promotion

**Test:** `WaitlistTest.withdrawalPromotesFirstInLine`

**Say:**
1. "The course is full. Can joins the waitlist, then Deniz."
2. "Ali withdraws. Can was first, so Can must be promoted. This is FIFO."
3. "I check **both lists**: Can is now enrolled **and** no longer on the waitlist, and Deniz moved up to position 1."
4. "If the code used `peek()` instead of `poll()`, Can would be in both lists at once. This test catches that."
5. "Promotion re-checks eligibility. If the first student got a hold while waiting, they are skipped (`ineligibleStudentIsSkippedDuringPromotion`)."
6. "The class has `@Timeout(2)`. Promotion uses a loop, so a looping bug fails after 2 seconds instead of freezing the suite."

### Closing (1 minute)

- Open `docs/results/coverage/index.html` (the JaCoCo report).
- Show `TEST_DESIGN.md` §9: "We injected 8 defects by hand and our tests caught all 8."

---

## 4. Likely questions

| Question | Answer |
|---|---|
| Verification vs validation? | Verification: did we build it right (does it meet the spec)? Validation: did we build the right thing (does it meet the user's need)? |
| What is a basis path? | An independent path through the CFG that adds at least one new edge. The number of basis paths = cyclomatic complexity V(G). |
| Why boundary values? | Defects cluster at the edges (`<` vs `<=`). The 7/8/9-digit cases caught a regex bug that the typical values missed. |
| Is 100% coverage enough? | No. Coverage shows code was *executed*, not that results were *checked*. That's why we assert the state and injected defects to prove the tests detect them. |
| Why does the regression defect break 16 tests, not 1? | Many tests depend on "full means full" (waitlist, decision table R5/R6). The regression test is the one that targets it directly. |
| Why exceptions for some errors and return values for others? | A malformed or impossible request (bad ID, enrolling twice) is a caller error, so it throws. A rule outcome (hold, full course) is a normal answer, so it is returned as `EnrollResult`. |
| Why `@BeforeEach`? | Every test starts from a fresh system, so tests are independent and can run in any order. |

---

## 5. If something goes wrong on the day

- **Maven can't download (no internet):** run the tests from IntelliJ. If you ran `mvn clean verify` once at home, the libraries are already in the local cache.
- **A test is red unexpectedly:** check that nobody left the regression defect (`<=`) in `Course.java` line 102.

---

## 6. Uploading to GitHub

Recommended: the leader pushes the shared code and documents, then **each member pushes their own test file**, so the GitHub history shows everyone's contribution.

**Leader (once):**

```bash
git init
git add pom.xml .gitignore README.md CONTRIBUTIONS.md PRESENTATION.md src/main docs src/test/java/com/swe431/registration/SharedModelTest.java src/test/java/com/swe431/registration/WaitlistTest.java
git commit -m "Course registration system, shared model and waitlist tests"
git branch -M main
git remote add origin https://github.com/S0liman7/swe431-course-registration.git
git push -u origin main
```

Create the empty repository on GitHub first, then go to **Settings → Collaborators** and add the other four members.

**Each member:**

```bash
git clone https://github.com/S0liman7/swe431-course-registration.git
cd swe431-course-registration
# copy your test file into src/test/java/com/swe431/registration/
git add src/test/java/com/swe431/registration/<YourTestFile>.java
git commit -m "Add <area> tests"
git pull --rebase
git push
```
