package com.swe431.registration;

/**
 * AREA 2 - result of {@link RegistrationSystem#checkEligibility(Student, Course)}.
 */
public enum Eligibility {
    ELIGIBLE(null),
    HOLD(EnrollResult.REJECTED_HOLD),
    MISSING_PREREQUISITE(EnrollResult.REJECTED_PREREQUISITE),
    CREDIT_LIMIT_EXCEEDED(EnrollResult.REJECTED_CREDIT_LIMIT);

    private final EnrollResult rejection;

    Eligibility(EnrollResult rejection) {
        this.rejection = rejection;
    }

    /** The matching enrollment rejection ({@code null} for {@link #ELIGIBLE}). */
    EnrollResult toRejection() {
        return rejection;
    }
}
