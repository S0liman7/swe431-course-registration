package com.swe431.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * AREA 3 - Course capacity and duplicate enrollment.
 * Owner: Member 3
 *
 * Rules under test:
 *   - a course never has more enrolled students than its capacity
 *   - when the course is full, the next student goes to the waitlist instead
 *   - enrolling in the same course twice throws IllegalStateException
 *   - capacity must be at least 1
 *
 * Group requirement covered here: the REGRESSION TEST
 * (regressionStudentBeyondCapacityIsNotEnrolled).
 */
@DisplayName("Area 3 - Course capacity and duplicate enrollment (Member 3)")
class CapacityAndDuplicateTest {

    private RegistrationSystem system;
    private Course testing;     // SWE431, capacity 2

    @BeforeEach
    void setUp() {
        system = new RegistrationSystem();
        testing = new Course("SWE431", "Software Testing", 6, 2);
        system.addCourse(testing);
        system.addCourse(new Course("CE302", "Software Design", 5, 2));
        for (String id : new String[] {"20230001", "20230002", "20230003"}) {
            system.registerStudent(new Student(id, "Student " + id));
        }
    }

    @Test
    @DisplayName("First enrollment takes one seat and adds the credits")
    void firstEnrollmentTakesOneSeat() {
        assertEquals(EnrollResult.ENROLLED, system.enroll("20230001", "SWE431"));

        Student s = system.getStudent("20230001");
        assertEquals(1, testing.getEnrolledCount());
        assertEquals(1, testing.getAvailableSeats());
        assertTrue(testing.isEnrolled(s));
        assertTrue(s.getEnrolledCourses().contains("SWE431"));
        assertEquals(6, s.getCreditLoad());
    }

    @Test
    @DisplayName("Boundary: the last seat (seat number = capacity) can still be taken")
    void lastSeatCanBeTaken() {
        system.enroll("20230001", "SWE431");
        assertEquals(EnrollResult.ENROLLED, system.enroll("20230002", "SWE431"));

        assertEquals(2, testing.getEnrolledCount());
        assertEquals(0, testing.getAvailableSeats());
        assertTrue(testing.isFull());
    }

    /**
     * REGRESSION TEST.
     * Defect: Course.hasFreeSeat() was written as "enrolled.size() <= capacity", so a
     * capacity-2 course accepted a 3rd student.
     * With the defect: the 3rd student is ENROLLED and the count is 3, so this test FAILS.
     * After the fix ("<"): the 3rd student is WAITLISTED and the count stays 2, so it PASSES.
     */
    @Test
    @Tag("regression")
    @DisplayName("REGRESSION: student number capacity+1 is waitlisted, never enrolled")
    void regressionStudentBeyondCapacityIsNotEnrolled() {
        system.enroll("20230001", "SWE431");
        system.enroll("20230002", "SWE431");

        EnrollResult third = system.enroll("20230003", "SWE431");

        assertEquals(EnrollResult.WAITLISTED, third);
        assertEquals(2, testing.getEnrolledCount(), "enrolled count must never exceed capacity");
        assertFalse(testing.isEnrolled(system.getStudent("20230003")));
        assertEquals(0, system.getStudent("20230003").getCreditLoad(), "no credits while waitlisted");
    }

    @Test
    @DisplayName("Enrolling twice in the same course throws and does not take a 2nd seat")
    void duplicateEnrollmentThrowsAndChangesNothing() {
        system.enroll("20230001", "SWE431");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> system.enroll("20230001", "SWE431"));

        assertTrue(ex.getMessage().contains("already enrolled"));
        assertEquals(1, testing.getEnrolledCount(), "still one seat");
        assertEquals(6, system.getStudent("20230001").getCreditLoad(), "credits not added twice");
    }

    @Test
    @DisplayName("Duplicate check is per course: the same student can take two different courses")
    void sameStudentCanEnrollInDifferentCourses() {
        assertEquals(EnrollResult.ENROLLED, system.enroll("20230001", "SWE431"));
        assertEquals(EnrollResult.ENROLLED, system.enroll("20230001", "CE302"));

        Student s = system.getStudent("20230001");
        assertEquals(2, s.getEnrolledCourses().size());
        assertEquals(11, s.getCreditLoad());   // 6 + 5
    }

    @ParameterizedTest(name = "[{index}] capacity {0} -> IllegalArgumentException")
    @ValueSource(ints = {0, -1})
    @DisplayName("Boundary: capacity below 1 is rejected")
    void capacityBelowOneIsRejected(int capacity) {
        assertThrows(IllegalArgumentException.class,
                () -> new Course("SWE499", "Capstone", 6, capacity));
    }

    @Test
    @DisplayName("Boundary: capacity 1 is valid and is full after one student")
    void capacityOneIsFullAfterOneStudent() {
        Course seminar = new Course("SWE490", "Seminar", 2, 1);
        system.addCourse(seminar);

        assertEquals(EnrollResult.ENROLLED, system.enroll("20230001", "SWE490"));
        assertEquals(EnrollResult.WAITLISTED, system.enroll("20230002", "SWE490"));
        assertEquals(1, seminar.getEnrolledCount());
    }
}
