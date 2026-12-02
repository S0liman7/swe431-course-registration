package com.swe431.registration;

import java.util.regex.Pattern;

/**
 * AREA 1 - Student ID and course code validation (Member 1).
 *
 * <p>Rules:
 * <ul>
 *   <li>Student ID: exactly 8 ASCII digits, e.g. {@code 20231234}.</li>
 *   <li>Course code: 2 to 4 uppercase letters followed by exactly 3 digits,
 *       e.g. {@code CE302}, {@code SWE431}, {@code MATH260}.</li>
 * </ul>
 * No trimming is done: an ID with spaces around it is invalid.
 */
public final class Validator {

    /** {@code \d} in Java only matches ASCII 0-9 (UNICODE_CHARACTER_CLASS is not set). */
    private static final Pattern STUDENT_ID = Pattern.compile("\\d{8}");
    private static final Pattern COURSE_CODE = Pattern.compile("[A-Z]{2,4}\\d{3}");

    private Validator() {
        // utility class
    }

    public static boolean isValidStudentId(String id) {
        return id != null && STUDENT_ID.matcher(id).matches();
    }

    public static boolean isValidCourseCode(String code) {
        return code != null && COURSE_CODE.matcher(code).matches();
    }

    /**
     * @return the same ID if it is valid
     * @throws IllegalArgumentException if the ID is null or not exactly 8 digits
     */
    public static String requireValidStudentId(String id) {
        if (!isValidStudentId(id)) {
            throw new IllegalArgumentException(
                    "Invalid student ID: '" + id + "' (expected exactly 8 digits)");
        }
        return id;
    }

    /**
     * @return the same code if it is valid
     * @throws IllegalArgumentException if the code is null or does not match LETTERS(2-4) + DIGITS(3)
     */
    public static String requireValidCourseCode(String code) {
        if (!isValidCourseCode(code)) {
            throw new IllegalArgumentException(
                    "Invalid course code: '" + code + "' (expected 2-4 uppercase letters + 3 digits)");
        }
        return code;
    }
}
