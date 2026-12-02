# Regression test: capacity off-by-one

| | |
|---|---|
| **Test** | `CapacityAndDuplicateTest.regressionStudentBeyondCapacityIsNotEnrolled()` (tagged `regression`) |
| **Owner** | Member 3 (Course capacity and duplicate enrollment) |
| **Defect** | `Course.hasFreeSeat()` returned `enrolled.size() <= capacity`, so a course with capacity 2 accepted a **3rd** student |
| **Fix** | `enrolled.size() < capacity` (see [`fix.diff`](fix.diff)) |
| **Location** | `src/main/java/com/swe431/registration/Course.java`, line 102 |

## What the test does

1. Course SWE431 has capacity 2.
2. Students 1 and 2 enroll and take both seats.
3. Student 3 tries to enroll.
4. **Expected:** `WAITLISTED`, enrolled count stays **2**, student 3 has **0** credits.

## Results

| Version | Student 3 result | Enrolled count | Regression test |
|---|---|---|---|
| With defect (`<=`) | `ENROLLED` | 3 | **FAILS**: `expected: <WAITLISTED> but was: <ENROLLED>` |
| After fix (`<`) | `WAITLISTED` | 2 | **PASSES** |

With the defect present, 16 of the 77 tests fail, because many tests (for example the waitlist tests) rely on "full means full". Inside `CapacityAndDuplicateTest` itself, 3 tests fail: the regression test, `lastSeatCanBeTaken` and `capacityOneIsFullAfterOneStudent`.

## How to reproduce it (do this live in the presentation, about 1 minute)

1. Open `Course.java` and change line 102 from `<` to `<=`:
   ```java
   return enrolled.size() <= capacity;   // DEFECT
   ```
2. Run only this test class:
   ```bash
   mvn test -Dtest=CapacityAndDuplicateTest
   ```
   The result is **red**: `REGRESSION: student number capacity+1 is waitlisted, never enrolled`, with the message `expected: <WAITLISTED> but was: <ENROLLED>`.
3. Change it back to `<` and run the same command again. The result is **green**.
4. Take a screenshot of both runs and save them as `docs/regression/before-fix.png` and `docs/regression/after-fix.png`.

The test stays in the final suite, so if anyone reintroduces this bug, the build fails immediately.
