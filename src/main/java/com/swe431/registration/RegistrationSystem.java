package com.swe431.registration;

import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

/**
 * Course registration system: enrollment, withdrawal and waitlist promotion.
 *
 * <p>Error handling convention:
 * <ul>
 *   <li>Malformed ID or course code: {@link IllegalArgumentException} (Area 1)</li>
 *   <li>Well-formed but unknown ID or code: {@link NoSuchElementException}</li>
 *   <li>Request that conflicts with the current state (enrolling twice, withdrawing
 *       when not enrolled): {@link IllegalStateException}</li>
 *   <li>Business-rule outcomes (hold, prerequisites, credit limit, full course):
 *       returned as an {@link EnrollResult}</li>
 * </ul>
 */
public class RegistrationSystem {

    /** Maximum credits a student may take in one semester. */
    public static final int MAX_CREDITS = 30;

    private final Map<String, Student> students = new HashMap<>();
    private final Map<String, Course> courses = new HashMap<>();

    // ===================== setup and lookup =====================

    public void registerStudent(Student student) {
        Objects.requireNonNull(student, "student");
        if (students.containsKey(student.getId())) {
            throw new IllegalStateException("Student already registered: " + student.getId());
        }
        students.put(student.getId(), student);
    }

    public void addCourse(Course course) {
        Objects.requireNonNull(course, "course");
        if (courses.containsKey(course.getCode())) {
            throw new IllegalStateException("Course already exists: " + course.getCode());
        }
        courses.put(course.getCode(), course);
    }

    /**
     * @throws IllegalArgumentException if the ID is malformed
     * @throws NoSuchElementException   if no student has this ID
     */
    public Student getStudent(String studentId) {
        Validator.requireValidStudentId(studentId);
        Student student = students.get(studentId);
        if (student == null) {
            throw new NoSuchElementException("Unknown student: " + studentId);
        }
        return student;
    }

    /**
     * @throws IllegalArgumentException if the code is malformed
     * @throws NoSuchElementException   if no course has this code
     */
    public Course getCourse(String courseCode) {
        Validator.requireValidCourseCode(courseCode);
        Course course = courses.get(courseCode);
        if (course == null) {
            throw new NoSuchElementException("Unknown course: " + courseCode);
        }
        return course;
    }

    // ===================== AREA 2 - eligibility =====================

    /**
     * Decides whether a student may take a course. The checks run in a fixed order and the
     * first failing check decides the result. This is the method used for the
     * control-flow graph (3 decisions, cyclomatic complexity 4).
     */
    public Eligibility checkEligibility(Student student, Course course) {
        if (student.hasHold()) {                                                // D1
            return Eligibility.HOLD;
        }
        if (!student.hasCompletedAll(course.getPrerequisites())) {              // D2
            return Eligibility.MISSING_PREREQUISITE;
        }
        if (student.getCreditLoad() + course.getCredits() > MAX_CREDITS) {      // D3
            return Eligibility.CREDIT_LIMIT_EXCEEDED;
        }
        return Eligibility.ELIGIBLE;
    }

    // ===================== enrollment (Areas 2, 3, 5) =====================

    /**
     * Tries to enroll a student in a course.
     *
     * @return ENROLLED, WAITLISTED or a REJECTED_* reason
     * @throws IllegalArgumentException if the ID or code is malformed
     * @throws NoSuchElementException   if the student or course does not exist
     * @throws IllegalStateException    if the student is already enrolled or already waitlisted
     */
    public EnrollResult enroll(String studentId, String courseCode) {
        Student student = getStudent(studentId);
        Course course = getCourse(courseCode);

        // Area 3 - duplicate enrollment
        if (course.isEnrolled(student)) {
            throw new IllegalStateException(student.getId() + " is already enrolled in " + course.getCode());
        }
        // Area 5 - duplicate waitlist entry
        if (course.isWaitlisted(student)) {
            throw new IllegalStateException(student.getId() + " is already on the waitlist for " + course.getCode());
        }

        // Area 2 - eligibility and prerequisites
        Eligibility eligibility = checkEligibility(student, course);
        if (eligibility != Eligibility.ELIGIBLE) {
            return eligibility.toRejection();
        }

        // Area 3 - capacity
        if (course.hasFreeSeat()) {
            addToCourse(student, course);
            return EnrollResult.ENROLLED;
        }

        // Area 5 - waitlist
        if (course.waitlistHasRoom()) {
            course.addToWaitlist(student);
            return EnrollResult.WAITLISTED;
        }
        return EnrollResult.REJECTED_WAITLIST_FULL;
    }

    // ===================== AREA 4 - withdrawal =====================

    /**
     * Withdraws an enrolled student from a course, frees the seat and promotes the next
     * eligible student from the waitlist.
     *
     * @return the promoted student, or empty if nobody was promoted
     * @throws IllegalStateException if the student is not enrolled in the course
     *         (a waitlisted student must use {@link #leaveWaitlist(String, String)})
     */
    public Optional<Student> withdraw(String studentId, String courseCode) {
        Student student = getStudent(studentId);
        Course course = getCourse(courseCode);
        if (!course.isEnrolled(student)) {
            throw new IllegalStateException(student.getId() + " is not enrolled in " + course.getCode());
        }
        course.removeStudent(student);
        student.recordWithdrawal(course);
        return promoteNext(course);
    }

    // ===================== AREA 5 - waitlist and promotion =====================

    /**
     * Removes a student from a course's waitlist. Everyone behind them moves up one place.
     *
     * @throws IllegalStateException if the student is not on the waitlist
     */
    public void leaveWaitlist(String studentId, String courseCode) {
        Student student = getStudent(studentId);
        Course course = getCourse(courseCode);
        if (!course.removeFromWaitlist(student)) {
            throw new IllegalStateException(student.getId() + " is not on the waitlist for " + course.getCode());
        }
    }

    /**
     * Fills a free seat from the front of the waitlist (first in, first out). Eligibility is
     * checked again, because it may have changed since the student joined the waitlist
     * (for example a new hold). Students who are no longer eligible lose their place.
     *
     * @return the promoted student, or empty if there was no free seat or no eligible student
     */
    public Optional<Student> promoteNext(Course course) {
        while (course.hasFreeSeat() && course.getWaitlistSize() > 0) {
            Student next = course.pollWaitlist();
            if (checkEligibility(next, course) == Eligibility.ELIGIBLE) {
                addToCourse(next, course);
                return Optional.of(next);
            }
        }
        return Optional.empty();
    }

    private void addToCourse(Student student, Course course) {
        course.addStudent(student);
        student.recordEnrollment(course);
    }
}
