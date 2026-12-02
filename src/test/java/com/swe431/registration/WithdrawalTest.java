package com.swe431.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * AREA 4 - Course withdrawal.
 * Owner: Member 4
 *
 * Rules under test:
 *   - withdrawing frees the seat, removes the course from the student and returns the credits
 *   - only an ENROLLED student can withdraw (otherwise IllegalStateException)
 *   - a waitlisted student must use leaveWaitlist(), not withdraw()
 *   - after withdrawing, the student may enroll again
 */
@DisplayName("Area 4 - Course withdrawal (Member 4)")
class WithdrawalTest {

    private RegistrationSystem system;
    private Course testing;      // SWE431, 6 credits, capacity 2
    private Course design;       // CE302,  5 credits, capacity 2
    private Student ali;         // enrolled in SWE431 by setUp

    @BeforeEach
    void setUp() {
        system = new RegistrationSystem();
        testing = new Course("SWE431", "Software Testing", 6, 2);
        design = new Course("CE302", "Software Design", 5, 2);
        system.addCourse(testing);
        system.addCourse(design);

        ali = new Student("20230001", "Ali");
        system.registerStudent(ali);
        system.registerStudent(new Student("20230002", "Busra"));
        system.registerStudent(new Student("20230003", "Can"));

        assertEquals(EnrollResult.ENROLLED, system.enroll("20230001", "SWE431"), "setup");
    }

    @Test
    @DisplayName("Withdrawal frees the seat in the course")
    void withdrawalFreesTheSeat() {
        system.withdraw("20230001", "SWE431");

        assertEquals(0, testing.getEnrolledCount());
        assertEquals(2, testing.getAvailableSeats());
        assertFalse(testing.isEnrolled(ali));
    }

    @Test
    @DisplayName("Withdrawal removes the course from the student and returns the 6 credits")
    void withdrawalUpdatesTheStudentRecord() {
        assertEquals(6, ali.getCreditLoad(), "precondition");

        system.withdraw("20230001", "SWE431");

        assertEquals(0, ali.getCreditLoad());
        assertFalse(ali.getEnrolledCourses().contains("SWE431"));
    }

    @Test
    @DisplayName("Withdrawing from a course you never enrolled in throws IllegalStateException")
    void withdrawWhenNotEnrolledThrows() {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> system.withdraw("20230002", "SWE431"));

        assertTrue(ex.getMessage().contains("not enrolled"));
        assertEquals(1, testing.getEnrolledCount(), "Ali must still be enrolled");
    }

    @Test
    @DisplayName("Withdrawing twice throws the 2nd time and the credit load never goes negative")
    void withdrawingTwiceThrowsAndCreditsStayAtZero() {
        system.withdraw("20230001", "SWE431");

        assertThrows(IllegalStateException.class, () -> system.withdraw("20230001", "SWE431"));
        assertEquals(0, ali.getCreditLoad(), "must be 0, not -6");
    }

    @Test
    @DisplayName("A student can enroll again after withdrawing")
    void canEnrollAgainAfterWithdrawal() {
        system.withdraw("20230001", "SWE431");

        assertEquals(EnrollResult.ENROLLED, system.enroll("20230001", "SWE431"));
        assertEquals(6, ali.getCreditLoad());
        assertEquals(1, testing.getEnrolledCount());
    }

    @Test
    @DisplayName("A waitlisted student cannot use withdraw() and keeps their waitlist place")
    void waitlistedStudentCannotWithdraw() {
        system.enroll("20230002", "SWE431");                       // course is now full (2/2)
        assertEquals(EnrollResult.WAITLISTED, system.enroll("20230003", "SWE431"));
        Student can = system.getStudent("20230003");

        assertThrows(IllegalStateException.class, () -> system.withdraw("20230003", "SWE431"));
        assertEquals(1, testing.getWaitlistPosition(can), "still first in line");
        assertEquals(2, testing.getEnrolledCount());
    }

    @Test
    @DisplayName("Withdrawing from one course leaves the student's other course untouched")
    void withdrawingFromOneCourseKeepsTheOther() {
        system.enroll("20230001", "CE302");
        assertEquals(11, ali.getCreditLoad(), "precondition: 6 + 5");

        system.withdraw("20230001", "SWE431");

        assertTrue(design.isEnrolled(ali));
        assertTrue(ali.getEnrolledCourses().contains("CE302"));
        assertEquals(5, ali.getCreditLoad());
    }
}
