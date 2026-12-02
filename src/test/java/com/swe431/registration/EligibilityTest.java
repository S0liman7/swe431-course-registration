package com.swe431.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * AREA 2 - Enrollment eligibility and prerequisites.
 * Owner: Member 2
 *
 * Rules under test (checked in this order, first failure wins):
 *   D1  a student with a hold is rejected
 *   D2  every prerequisite must be completed
 *   D3  current credit load + course credits must be <= 30
 *
 * Group requirements covered here:
 *   - the ENROLLMENT DECISION TABLE (rules R1-R6 below)
 *   - CONTROL-FLOW GRAPH + BASIS PATHS for checkEligibility() (paths P1-P4 below)
 * See docs/TEST_DESIGN.md for the table and the graph.
 */
@DisplayName("Area 2 - Enrollment eligibility and prerequisites (Member 2)")
class EligibilityTest {

    private RegistrationSystem system;
    private Course testing;        // SWE431, 6 credits, requires SWE332

    @BeforeEach
    void setUp() {
        system = new RegistrationSystem();
        testing = new Course("SWE431", "Software Testing", 6, 30).addPrerequisite("SWE332");
    }

    /** A student who passes every check for SWE431: no hold, SWE332 done, 0 credits. */
    private Student eligibleStudent() {
        Student s = new Student("20230010", "Sara");
        s.addCompletedCourse("SWE332");
        return s;
    }

    // ================================================================
    // Enrollment decision table (one invocation per rule)
    // Don't-care cells are filled with the PASSING value, so each rule is
    // decided by exactly one condition.
    // ================================================================

    @ParameterizedTest(name = "{0}: hold={1}, prereqsDone={2}, load={3}+6, seatFree={4}, waitlistRoom={5} -> {6}")
    @CsvSource({
        // rule hold   prereq load seat   wlRoom  expected
        "R1,   true,  true,  0,  true,  true,  REJECTED_HOLD",
        "R2,   false, false, 0,  true,  true,  REJECTED_PREREQUISITE",
        "R3,   false, true,  25, true,  true,  REJECTED_CREDIT_LIMIT",
        "R4,   false, true,  24, true,  true,  ENROLLED",
        "R5,   false, true,  24, false, true,  WAITLISTED",
        "R6,   false, true,  24, false, false, REJECTED_WAITLIST_FULL"
    })
    @DisplayName("Enrollment decision table R1-R6")
    void enrollmentDecisionTable(String rule, boolean hold, boolean prereqsDone, int creditLoad,
                                 boolean seatFree, boolean waitlistRoom, EnrollResult expected) {
        // capacity 1 and waitlist limit 1 make "full" easy to set up
        Course course = new Course("SWE431", "Software Testing", 6, 1, 1).addPrerequisite("SWE332");
        system.addCourse(course);

        if (!seatFree) {
            Student seatHolder = new Student("20230001", "Seat Holder");
            seatHolder.addCompletedCourse("SWE332");
            system.registerStudent(seatHolder);
            assertEquals(EnrollResult.ENROLLED, system.enroll("20230001", "SWE431"), "setup: fill the only seat");
        }
        if (!waitlistRoom) {
            Student waiting = new Student("20230002", "Waiting");
            waiting.addCompletedCourse("SWE332");
            system.registerStudent(waiting);
            assertEquals(EnrollResult.WAITLISTED, system.enroll("20230002", "SWE431"), "setup: fill the waitlist");
        }

        Student applicant = new Student("20230005", "Applicant");
        applicant.setHold(hold);
        if (prereqsDone) {
            applicant.addCompletedCourse("SWE332");
        }
        applicant.setCreditLoad(creditLoad);
        system.registerStudent(applicant);

        EnrollResult actual = system.enroll("20230005", "SWE431");

        assertEquals(expected, actual, rule);
        // state checks: only ENROLLED takes a seat and adds credits, only WAITLISTED joins the queue
        assertEquals(expected == EnrollResult.ENROLLED, course.isEnrolled(applicant), rule + " seat");
        assertEquals(expected == EnrollResult.WAITLISTED, course.isWaitlisted(applicant), rule + " waitlist");
        assertEquals(expected == EnrollResult.ENROLLED ? creditLoad + 6 : creditLoad,
                applicant.getCreditLoad(), rule + " credit load");
    }

    // ================================================================
    // Basis paths of checkEligibility()   V(G) = 3 decisions + 1 = 4
    // ================================================================

    @Test
    @DisplayName("P1 (D1 true): student with a hold -> HOLD")
    void basisPathP1Hold() {
        Student s = eligibleStudent();
        s.setHold(true);
        assertEquals(Eligibility.HOLD, system.checkEligibility(s, testing));
    }

    @Test
    @DisplayName("P2 (D1 false, D2 true): prerequisite SWE332 missing -> MISSING_PREREQUISITE")
    void basisPathP2MissingPrerequisite() {
        Student s = new Student("20230011", "Yusuf");   // completed nothing
        assertEquals(Eligibility.MISSING_PREREQUISITE, system.checkEligibility(s, testing));
    }

    @Test
    @DisplayName("P3 (D1 false, D2 false, D3 true): 25 + 6 = 31 credits -> CREDIT_LIMIT_EXCEEDED")
    void basisPathP3CreditLimitExceeded() {
        Student s = eligibleStudent();
        s.setCreditLoad(25);    // one credit above the boundary after adding 6
        assertEquals(Eligibility.CREDIT_LIMIT_EXCEEDED, system.checkEligibility(s, testing));
    }

    @Test
    @DisplayName("P4 (all decisions false): all checks pass -> ELIGIBLE")
    void basisPathP4Eligible() {
        assertEquals(Eligibility.ELIGIBLE, system.checkEligibility(eligibleStudent(), testing));
    }

    // ================================================================
    // Boundary and priority tests
    // ================================================================

    @Test
    @DisplayName("Boundary: 24 + 6 = exactly 30 credits is still ELIGIBLE (catches > vs >= mistakes)")
    void exactlyAtCreditLimitIsEligible() {
        Student s = eligibleStudent();
        s.setCreditLoad(24);
        assertEquals(Eligibility.ELIGIBLE, system.checkEligibility(s, testing));
    }

    @Test
    @DisplayName("Boundary: a course with zero prerequisites accepts a student who completed nothing")
    void courseWithNoPrerequisitesIsOpenToEveryone() {
        Course intro = new Course("CE102", "Programming I", 6, 30);
        Student freshman = new Student("20250001", "Freshman");
        assertEquals(Eligibility.ELIGIBLE, system.checkEligibility(freshman, intro));
    }

    @Test
    @DisplayName("Completing only 1 of 2 prerequisites is not enough")
    void partiallyCompletedPrerequisitesAreNotEnough() {
        Course capstone = new Course("SWE499", "Capstone", 6, 30)
                .addPrerequisite("SWE332")
                .addPrerequisite("SWE431");
        Student s = eligibleStudent();   // has SWE332 only
        assertEquals(Eligibility.MISSING_PREREQUISITE, system.checkEligibility(s, capstone));
    }

    @Test
    @DisplayName("Order: hold is reported even when prerequisites and credit limit also fail")
    void holdIsCheckedFirst() {
        Student s = new Student("20230012", "Mert");
        s.setHold(true);
        s.setCreditLoad(30);    // would also fail D3, and has no prerequisites (fails D2)
        assertEquals(Eligibility.HOLD, system.checkEligibility(s, testing));
    }

    @Test
    @DisplayName("Order: missing prerequisite is reported before the credit limit")
    void prerequisitesAreCheckedBeforeCreditLimit() {
        Student s = new Student("20230013", "Lina");
        s.setCreditLoad(30);    // would also fail D3
        assertEquals(Eligibility.MISSING_PREREQUISITE, system.checkEligibility(s, testing));
    }
}
