package com.swe431.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

/**
 * AREA 1 - Student ID and course code validation.
 * Owner: Member 1
 *
 * Rules under test:
 *   Student ID  = exactly 8 ASCII digits
 *   Course code = 2-4 uppercase letters + exactly 3 digits
 *
 * Technique: equivalence partitioning + boundary value analysis, written as
 * parameterized tests (group requirement: "a parameterized test").
 */
@DisplayName("Area 1 - Student ID and course code validation (Member 1)")
class ValidationTest {

    private RegistrationSystem system;
    private Student ali;
    private Course testing;

    @BeforeEach
    void setUp() {
        system = new RegistrationSystem();
        ali = new Student("20231234", "Ali");
        testing = new Course("SWE431", "Software Testing", 6, 30);
        system.registerStudent(ali);
        system.addCourse(testing);
    }

    // ---------------------------------------------------------------- student IDs

    @ParameterizedTest(name = "[{index}] \"{0}\" is valid = {1}  ({2})")
    @CsvSource({
        "20231234,    true,  typical 8-digit ID",
        "00000000,    true,  lowest 8-digit value",
        "99999999,    true,  highest 8-digit value",
        "2023123,     false, 7 digits - one below the length boundary",
        "202312345,   false, 9 digits - one above the length boundary",
        "2023123A,    false, 8 characters but contains a letter",
        "2023-123,    false, 8 characters but contains a symbol",
        "' 20231234', false, leading space is not trimmed",
        "'20231234 ', false, trailing space is not trimmed"
    })
    @DisplayName("Student ID format (valid / invalid / boundary)")
    void studentIdFormat(String id, boolean expected, String reason) {
        assertEquals(expected, Validator.isValidStudentId(id), reason);
    }

    @ParameterizedTest(name = "[{index}] null or empty student ID -> invalid")
    @NullAndEmptySource
    @DisplayName("Null and empty student IDs are invalid")
    void nullOrEmptyStudentIdIsInvalid(String id) {
        assertFalse(Validator.isValidStudentId(id));
    }

    @Test
    @DisplayName("Arabic-Indic digits are rejected (Java regex \\d matches ASCII 0-9 only)")
    void nonAsciiDigitsAreRejected() {
        // 20231234 written with Arabic-Indic digits (U+0660 to U+0669)
        String arabicIndicId = "٢٠٢٣١٢٣٤";
        assertEquals(8, arabicIndicId.length());
        assertFalse(Validator.isValidStudentId(arabicIndicId));
    }

    // ---------------------------------------------------------------- course codes

    @ParameterizedTest(name = "[{index}] \"{0}\" is valid = {1}  ({2})")
    @CsvSource({
        "CE302,     true,  2 letters - lower boundary",
        "SWE431,    true,  3 letters - typical",
        "MATH260,   true,  4 letters - upper boundary",
        "S431,      false, 1 letter - below the lower boundary",
        "MATHS260,  false, 5 letters - above the upper boundary",
        "SWE43,     false, 2 digits - one digit too few",
        "SWE4310,   false, 4 digits - one digit too many",
        "swe431,    false, lowercase letters",
        "'SWE 431', false, space inside the code",
        "431SWE,    false, digits before letters"
    })
    @DisplayName("Course code format (valid / invalid / boundary)")
    void courseCodeFormat(String code, boolean expected, String reason) {
        assertEquals(expected, Validator.isValidCourseCode(code), reason);
    }

    @ParameterizedTest(name = "[{index}] null or empty course code -> invalid")
    @NullAndEmptySource
    @DisplayName("Null and empty course codes are invalid")
    void nullOrEmptyCourseCodeIsInvalid(String code) {
        assertFalse(Validator.isValidCourseCode(code));
    }

    // ---------------------------------------------------------------- exceptions + state

    @Test
    @DisplayName("Creating a student with a 4-digit ID throws IllegalArgumentException")
    void invalidStudentIdIsRejectedAtConstruction() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new Student("1234", "Omar"));
        assertTrue(ex.getMessage().contains("1234"), "message should name the bad ID");
    }

    @Test
    @DisplayName("Creating a course with a lowercase code throws IllegalArgumentException")
    void invalidCourseCodeIsRejectedAtConstruction() {
        assertThrows(IllegalArgumentException.class,
                () -> new Course("swe431", "Software Testing", 6, 30));
    }

    @Test
    @DisplayName("enroll() with a malformed course code throws and changes nothing")
    void enrollWithMalformedCourseCodeThrowsAndChangesNothing() {
        assertThrows(IllegalArgumentException.class, () -> system.enroll("20231234", "SWE-431"));

        assertEquals(0, testing.getEnrolledCount(), "no seat may be taken");
        assertEquals(0, ali.getCreditLoad(), "no credits may be added");
        assertTrue(ali.getEnrolledCourses().isEmpty());
    }

    @Test
    @DisplayName("A well-formed but unknown student ID throws NoSuchElementException, not IllegalArgumentException")
    void wellFormedButUnknownStudentIdThrowsNoSuchElement() {
        // 99999999 passes format validation, so the error must be "unknown", not "malformed"
        assertTrue(Validator.isValidStudentId("99999999"));
        assertThrows(NoSuchElementException.class, () -> system.enroll("99999999", "SWE431"));
        assertEquals(0, testing.getEnrolledCount());
    }
}
