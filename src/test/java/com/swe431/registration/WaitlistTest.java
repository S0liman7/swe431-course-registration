package com.swe431.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * AREA 5 - Waitlist and promotion.
 * Owner: Member 5 (Soliman, team leader)
 *
 * Rules under test:
 *   - when the course is full, enroll() puts the student at the end of the waitlist
 *   - the waitlist is first-in-first-out and holds at most 3 students
 *   - a student cannot be on the same waitlist twice
 *   - when an enrolled student withdraws, the first ELIGIBLE student in line is promoted
 *     and removed from the waitlist; ineligible students lose their place
 *   - leaving the waitlist moves everyone behind up one place
 *
 * Setup: SWE431 has capacity 2 and is already full with Ali and Busra.
 *
 * promoteNext() contains a loop. @Timeout makes a looping defect (for example peek()
 * instead of poll(), which never removes an ineligible student) FAIL after 2 seconds
 * instead of hanging the whole suite.
 */
@Timeout(2)
@DisplayName("Area 5 - Waitlist and promotion (Member 5)")
class WaitlistTest {

    private RegistrationSystem system;
    private Course testing;
    private Student can;
    private Student deniz;
    private Student elif;

    @BeforeEach
    void setUp() {
        system = new RegistrationSystem();
        testing = new Course("SWE431", "Software Testing", 6, 2, 3);   // capacity 2, waitlist limit 3
        system.addCourse(testing);

        system.registerStudent(new Student("20230001", "Ali"));
        system.registerStudent(new Student("20230002", "Busra"));
        can = new Student("20230003", "Can");
        deniz = new Student("20230004", "Deniz");
        elif = new Student("20230005", "Elif");
        system.registerStudent(can);
        system.registerStudent(deniz);
        system.registerStudent(elif);
        system.registerStudent(new Student("20230006", "Fatma"));

        system.enroll("20230001", "SWE431");
        system.enroll("20230002", "SWE431");
        assertTrue(testing.isFull(), "setup: course must start full");
    }

    @Test
    @DisplayName("Full course: the next student is WAITLISTED, not enrolled, and pays no credits yet")
    void fullCourseAddsStudentToWaitlist() {
        assertEquals(EnrollResult.WAITLISTED, system.enroll("20230003", "SWE431"));

        assertEquals(2, testing.getEnrolledCount(), "enrolled count unchanged");
        assertEquals(1, testing.getWaitlistSize());
        assertEquals(1, testing.getWaitlistPosition(can));
        assertFalse(testing.isEnrolled(can));
        assertEquals(0, can.getCreditLoad());
    }

    @Test
    @DisplayName("Withdrawal promotes the FIRST student in line and removes them from the waitlist")
    void withdrawalPromotesFirstInLine() {
        system.enroll("20230003", "SWE431");   // Can   -> position 1
        system.enroll("20230004", "SWE431");   // Deniz -> position 2

        Optional<Student> promoted = system.withdraw("20230001", "SWE431");

        assertEquals(Optional.of(can), promoted, "Can was first, so Can is promoted");
        assertTrue(testing.isEnrolled(can));
        assertFalse(testing.isWaitlisted(can), "promoted student must leave the waitlist");
        assertEquals(1, testing.getWaitlistPosition(deniz), "Deniz moves up to position 1");
        assertEquals(2, testing.getEnrolledCount(), "course is full again");
        assertEquals(6, can.getCreditLoad(), "credits charged on promotion");
    }

    @Test
    @DisplayName("Boundary: withdrawal with an EMPTY waitlist promotes nobody and leaves the seat open")
    void emptyWaitlistLeavesSeatOpen() {
        Optional<Student> promoted = system.withdraw("20230001", "SWE431");

        assertEquals(Optional.empty(), promoted);
        assertEquals(1, testing.getAvailableSeats());
        assertEquals(0, testing.getWaitlistSize());
    }

    @Test
    @DisplayName("Joining the same waitlist twice throws IllegalStateException")
    void cannotJoinWaitlistTwice() {
        system.enroll("20230003", "SWE431");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> system.enroll("20230003", "SWE431"));

        assertTrue(ex.getMessage().contains("waitlist"));
        assertEquals(1, testing.getWaitlistSize(), "still only one entry");
    }

    @Test
    @DisplayName("Boundary: the 3rd student fills the waitlist (limit 3), the 4th is REJECTED_WAITLIST_FULL")
    void waitlistLimitBoundary() {
        assertEquals(EnrollResult.WAITLISTED, system.enroll("20230003", "SWE431"));
        assertEquals(EnrollResult.WAITLISTED, system.enroll("20230004", "SWE431"));
        assertEquals(EnrollResult.WAITLISTED, system.enroll("20230005", "SWE431"));   // at the limit

        assertEquals(EnrollResult.REJECTED_WAITLIST_FULL, system.enroll("20230006", "SWE431"));  // over

        assertEquals(3, testing.getWaitlistSize());
        assertFalse(testing.isWaitlisted(system.getStudent("20230006")));
    }

    @Test
    @DisplayName("Leaving the waitlist moves everyone behind up one place")
    void leavingWaitlistMovesOthersUp() {
        system.enroll("20230003", "SWE431");   // Can
        system.enroll("20230004", "SWE431");   // Deniz
        system.enroll("20230005", "SWE431");   // Elif

        system.leaveWaitlist("20230004", "SWE431");

        assertEquals(List.of(can, elif), testing.getWaitlist());
        assertEquals(2, testing.getWaitlistPosition(elif), "Elif moves from 3 to 2");
        assertEquals(-1, testing.getWaitlistPosition(deniz));
    }

    @Test
    @DisplayName("Leaving a waitlist you are not on throws IllegalStateException")
    void leavingWaitlistWhenNotOnItThrows() {
        assertThrows(IllegalStateException.class, () -> system.leaveWaitlist("20230003", "SWE431"));
    }

    @Test
    @DisplayName("Two withdrawals promote in first-in-first-out order")
    void promotionsFollowFifoOrder() {
        system.enroll("20230003", "SWE431");   // Can
        system.enroll("20230004", "SWE431");   // Deniz
        system.enroll("20230005", "SWE431");   // Elif

        assertEquals(Optional.of(can), system.withdraw("20230001", "SWE431"));
        assertEquals(Optional.of(deniz), system.withdraw("20230002", "SWE431"));

        assertEquals(List.of(elif), testing.getWaitlist());
        assertTrue(testing.isEnrolled(can));
        assertTrue(testing.isEnrolled(deniz));
    }

    @Test
    @DisplayName("A waitlisted student who became ineligible (new hold) is skipped and loses the place")
    void ineligibleStudentIsSkippedDuringPromotion() {
        system.enroll("20230003", "SWE431");   // Can   -> position 1
        system.enroll("20230004", "SWE431");   // Deniz -> position 2
        can.setHold(true);                     // Can gets a hold while waiting

        Optional<Student> promoted = system.withdraw("20230001", "SWE431");

        assertEquals(Optional.of(deniz), promoted);
        assertFalse(testing.isEnrolled(can));
        assertFalse(testing.isWaitlisted(can), "ineligible student is removed from the waitlist");
        assertEquals(0, testing.getWaitlistSize());
    }

    @Test
    @DisplayName("If nobody in line is eligible, the seat stays open and the waitlist is emptied")
    void noEligibleStudentLeavesSeatOpen() {
        system.enroll("20230003", "SWE431");
        can.setCreditLoad(28);                 // 28 + 6 = 34 > 30, no longer eligible

        Optional<Student> promoted = system.withdraw("20230001", "SWE431");

        assertEquals(Optional.empty(), promoted);
        assertEquals(1, testing.getAvailableSeats());
        assertEquals(0, testing.getWaitlistSize());
    }
}
