# SWE431 Course Registration System: JUnit 5 Group Project

A small course registration system in Java, verified with **JUnit 5**.
The system validates student IDs and course codes, checks enrollment eligibility and prerequisites, enforces course capacity, handles withdrawal, and manages a first-in-first-out waitlist with automatic promotion.

**77 JUnit test invocations** · parameterized tests · exception assertions · enrollment decision table · control-flow graph with basis paths · regression test · JaCoCo coverage

## Project website

**[Open the project website](https://s0liman7.github.io/swe431-course-registration/)**. You can try every feature of the system in the browser, see how each one is tested, and open the results dashboard, the coverage report, the code guide and the presentation.

Offline, open [`docs/index.html`](docs/index.html) in a browser.

| Page | Online | In the repository |
|---|---|---|
| Project website | [link](https://s0liman7.github.io/swe431-course-registration/) | `docs/index.html` |
| Results dashboard | [link](https://s0liman7.github.io/swe431-course-registration/results/) | `docs/results/index.html` |
| JaCoCo coverage report | [link](https://s0liman7.github.io/swe431-course-registration/results/coverage/) | `docs/results/coverage/index.html` |
| Code explained (classes and slides) | [link](https://s0liman7.github.io/swe431-course-registration/presentation/code-explained/) | `docs/presentation/code-explained/index.html` |

---

## Team

| Member | Name | Project area | Test class |
|---|---|---|---|
| 1 | Mohamed Miloud Askri | Student ID and course code validation | `ValidationTest` |
| 2 | Albaraa Baroudy | Enrollment eligibility and prerequisites | `EligibilityTest` |
| 3 | Samir Maghrabi | Course capacity and duplicate enrollment | `CapacityAndDuplicateTest` |
| 4 | MHD Ali Al Tabaa | Course withdrawal | `WithdrawalTest` |
| 5 | Soliman Sabawi (team leader) | Waitlist and promotion | `WaitlistTest` |

The shared classes (`Student`, `Course`, `RegistrationSystem`) are checked by `SharedModelTest`.
Details of who did what are in [`CONTRIBUTIONS.md`](CONTRIBUTIONS.md).

---

## Requirements

- **JDK 17 or newer** (`java -version`)
- **Maven 3.8+** (`mvn -version`). IntelliJ IDEA already includes Maven, so you don't need to install it separately.

Maven downloads JUnit 5.11.4 and JaCoCo 0.8.13 automatically the first time you build.

---

## How to run

### Command line

```bash
# run the whole JUnit suite
mvn test

# run the tests AND generate the coverage report
mvn clean verify
# then open target/site/jacoco/index.html in a browser

# run one area only
mvn test -Dtest=WaitlistTest

# run only the regression test (JUnit tag "regression")
mvn test -Dgroups=regression
```

Expected result:

```
Tests run: 77, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

### IntelliJ IDEA

1. **File → Open** and select this folder. IntelliJ detects `pom.xml` and imports the project.
2. Right-click `src/test/java` → **Run 'All Tests'**.
3. For coverage: right-click `src/test/java` → **More Run/Debug → Run 'All Tests' with Coverage**.

### VS Code

Install the *Extension Pack for Java*, open the folder, then use the **Testing** panel (beaker icon) → **Run All Tests**.

### Troubleshooting

| Problem | Fix |
|---|---|
| `release version 17 not supported` | Install JDK 17 or newer and make sure `JAVA_HOME` points to it |
| JaCoCo error on a very new JDK | Change `<jacoco.version>` in `pom.xml` to the latest JaCoCo release |
| A test is unexpectedly red | Check that `Course.java` line 102 says `<` and not `<=` (that is the regression demo defect) |

---

## Project structure

```
.
├── pom.xml                          Maven build (JUnit 5 + JaCoCo)
├── README.md                        this file
├── CONTRIBUTIONS.md                 each member's contribution
├── PRESENTATION.md                  15-minute presentation plan and scripts
├── src
│   ├── main/java/com/swe431/registration
│   │   ├── Validator.java           Area 1: ID and course-code rules
│   │   ├── Student.java
│   │   ├── Course.java              capacity (Area 3) + waitlist (Area 5)
│   │   ├── RegistrationSystem.java  eligibility, enroll, withdraw, promote
│   │   ├── Eligibility.java
│   │   └── EnrollResult.java
│   └── test/java/com/swe431/registration
│       ├── ValidationTest.java            Member 1
│       ├── EligibilityTest.java           Member 2 (decision table + basis paths)
│       ├── CapacityAndDuplicateTest.java  Member 3 (regression test)
│       ├── WithdrawalTest.java            Member 4
│       ├── WaitlistTest.java              Member 5
│       └── SharedModelTest.java           shared classes
├── tools
│   ├── build-report.ps1             builds docs/results (tests, coverage, dashboard) in one command
│   └── report-theme/                colorful CSS for the coverage report
└── docs
    ├── index.html                   the project website (also served by GitHub Pages)
    ├── TEST_DESIGN.md               test design: rules, test tables, decision table, CFG, basis paths
    ├── images/cfg-checkEligibility.png
    ├── regression/                  regression defect, fix.diff, how to reproduce
    ├── results/                     dashboard (index.html), JUnit results, coverage report (generated, see below)
    └── presentation/                PowerPoint (19 slides), team guide, code-explained page
```

---

## Documentation

| Document | Contents |
|---|---|
| [`docs/TEST_DESIGN.md`](docs/TEST_DESIGN.md) | Business rules, test strategy, every test with its expected result and justification, **decision table**, **control-flow graph + basis paths**, defect-detection check |
| [`docs/regression/README.md`](docs/regression/README.md) | The regression defect, the fix, and how to show fail → pass |
| [`CONTRIBUTIONS.md`](CONTRIBUTIONS.md) | Contribution record |
| [`PRESENTATION.md`](PRESENTATION.md) | Presentation plan |
| [`docs/presentation/`](docs/presentation) | The PowerPoint with speaker notes, the team guide (Word and PDF) and the code-explained page |

---

## Generating the submission results

Run this once before submitting, then commit the `docs/results` folder:

```bash
mvn clean verify
```

Or do every step below in one go, including the colorful dashboard at `docs/results/index.html`:

```bash
powershell -ExecutionPolicy Bypass -File tools\build-report.ps1
```

| Copy from | To |
|---|---|
| Screenshot of the console showing `Tests run: 77, Failures: 0` | `docs/results/junit-run.png` |
| `target/surefire-reports/` (the `.txt` and `.xml` files) | `docs/results/surefire-reports/` |
| `target/site/jacoco/` (whole folder) | `docs/results/coverage/` |
| Screenshot of `target/site/jacoco/index.html` | `docs/results/coverage.png` |
