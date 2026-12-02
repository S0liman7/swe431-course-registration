package com.swe431.registration;

/**
 * Outcome of {@link RegistrationSystem#enroll(String, String)}.
 *
 * <p>Business-rule outcomes are returned as values. Requests that are wrong in themselves
 * (bad ID format, unknown student, enrolling twice) throw exceptions instead.
 */
public enum EnrollResult {
    /** The student took a seat in the course. */
    ENROLLED,
    /** The course was full, so the student was added to the end of the waitlist. */
    WAITLISTED,
    /** The student has an administrative hold. */
    REJECTED_HOLD,
    /** At least one prerequisite has not been completed. */
    REJECTED_PREREQUISITE,
    /** Taking the course would push the student above {@link RegistrationSystem#MAX_CREDITS}. */
    REJECTED_CREDIT_LIMIT,
    /** The course and its waitlist are both full. */
    REJECTED_WAITLIST_FULL
}
