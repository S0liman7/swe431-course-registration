package com.swe431.registration;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.NoSuchElementException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Shared model and setup checks (Student, Course, RegistrationSystem lookups).
 * Owner: team leader (Member 5), written while building the shared classes
 * that all five areas depend on.
 */
@DisplayName("Shared model - Student, Course and system setup (team leader)")
class SharedModelTest {

    private RegistrationSystem system;

    @BeforeEach
    void setUp() {
        system = new RegistrationSystem();
    }

    @Test
    @DisplayName("Constructors store their values; a new course has the default waitlist limit of 3")
    void constructorsStoreValues() {
        Student s = new Student("20231234", "Ali");
        Course c = new Course("SWE431", "Software Testing", 6, 30);

        assertAll(
            () -> assertEquals("20231234", s.getId()),
            () -> assertEquals("Ali", s.getName()),
            () -> assertEquals("SWE431", c.getCode()),
            () -> assertEquals("Software Testing", c.getTitle()),
            () -> assertEquals(6, c.getCredits()),
            () -> assertEquals(30, c.getCapacity()),
            () -> assertEquals(Course.DEFAULT_WAITLIST_LIMIT, c.getWaitlistLimit()),
            () -> assertTrue(c.getPrerequisites().isEmpty())
        );
    }

    @Test
    @DisplayName("Invalid course arguments are rejected: blank title, 0 credits, negative waitlist limit")
    void invalidCourseArgumentsAreRejected() {
        assertAll(
            () -> assertThrows(IllegalArgumentException.class, () -> new Course("SWE431", " ", 6, 30)),
            () -> assertThrows(IllegalArgumentException.class, () -> new Course("SWE431", null, 6, 30)),
            () -> assertThrows(IllegalArgumentException.class, () -> new Course("SWE431", "Testing", 0, 30)),
            () -> assertThrows(IllegalArgumentException.class, () -> new Course("SWE431", "Testing", 6, 30, -1))
        );
    }

    @Test
    @DisplayName("Invalid student arguments are rejected: blank name, negative credit load")
    void invalidStudentArgumentsAreRejected() {
        Student s = new Student("20231234", "Ali");
        assertAll(
            () -> assertThrows(IllegalArgumentException.class, () -> new Student("20231234", "")),
            () -> assertThrows(IllegalArgumentException.class, () -> new Student("20231234", null)),
            () -> assertThrows(IllegalArgumentException.class, () -> s.setCreditLoad(-1))
        );
    }

    @Test
    @DisplayName("A course cannot be its own prerequisite, and prerequisite codes are validated")
    void prerequisiteRules() {
        Course c = new Course("SWE431", "Software Testing", 6, 30);
        assertThrows(IllegalArgumentException.class, () -> c.addPrerequisite("SWE431"));
        assertThrows(IllegalArgumentException.class, () -> c.addPrerequisite("swe332"));
    }

    @Test
    @DisplayName("Students are equal when their IDs are equal")
    void studentEqualityIsById() {
        Student a = new Student("20231234", "Ali");
        Student sameId = new Student("20231234", "Ali Second Copy");
        Student other = new Student("20239999", "Other");

        assertEquals(a, sameId);
        assertEquals(a.hashCode(), sameId.hashCode());
        assertNotEquals(a, other);
        assertNotEquals(a, "20231234");
    }

    @Test
    @DisplayName("Registering the same student or course twice throws IllegalStateException")
    void duplicateRegistrationIsRejected() {
        system.registerStudent(new Student("20231234", "Ali"));
        system.addCourse(new Course("SWE431", "Software Testing", 6, 30));

        assertThrows(IllegalStateException.class, () -> system.registerStudent(new Student("20231234", "Ali")));
        assertThrows(IllegalStateException.class,
                () -> system.addCourse(new Course("SWE431", "Another Title", 6, 30)));
    }

    @Test
    @DisplayName("A well-formed but unknown course code throws NoSuchElementException")
    void unknownCourseThrowsNoSuchElement() {
        assertThrows(NoSuchElementException.class, () -> system.getCourse("SWE999"));
    }

    @Test
    @DisplayName("Lists returned by Course are read-only, so tests cannot bypass the system")
    void returnedListsAreReadOnly() {
        Student ali = new Student("20231234", "Ali");
        Course c = new Course("SWE431", "Software Testing", 6, 30);
        system.registerStudent(ali);
        system.addCourse(c);
        system.enroll("20231234", "SWE431");

        assertEquals(1, c.getEnrolledStudents().size());
        assertThrows(UnsupportedOperationException.class, () -> c.getEnrolledStudents().clear());
        assertThrows(UnsupportedOperationException.class, () -> c.getWaitlist().add(ali));
        assertThrows(UnsupportedOperationException.class, () -> ali.getEnrolledCourses().clear());
    }

    @Test
    @DisplayName("toString() and hasCompleted() give readable, correct information")
    void toStringAndHasCompleted() {
        Student ali = new Student("20231234", "Ali");
        ali.addCompletedCourse("SWE332");
        Course c = new Course("SWE431", "Software Testing", 6, 30);

        assertTrue(ali.hasCompleted("SWE332"));
        assertEquals("Ali (20231234)", ali.toString());
        assertEquals("SWE431 Software Testing [0/30, waitlist 0/3]", c.toString());
    }
}
