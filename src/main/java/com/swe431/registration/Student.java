package com.swe431.registration;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * A student. Two students are equal when they have the same ID.
 */
public class Student {

    private final String id;
    private final String name;
    private final Set<String> completedCourses = new HashSet<>();
    private final Set<String> enrolledCourses = new LinkedHashSet<>();
    private int creditLoad;
    private boolean hold;

    /**
     * @throws IllegalArgumentException if the ID is invalid or the name is blank
     */
    public Student(String id, String name) {
        this.id = Validator.requireValidStudentId(id);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Student name must not be blank");
        }
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    // ----- completed courses (used for prerequisites) -----

    public void addCompletedCourse(String courseCode) {
        completedCourses.add(Validator.requireValidCourseCode(courseCode));
    }

    public boolean hasCompleted(String courseCode) {
        return completedCourses.contains(courseCode);
    }

    /** True when every code in {@code courseCodes} has been completed (true for an empty list). */
    public boolean hasCompletedAll(Collection<String> courseCodes) {
        return completedCourses.containsAll(courseCodes);
    }

    // ----- administrative hold (e.g. unpaid fees) -----

    public boolean hasHold() {
        return hold;
    }

    public void setHold(boolean hold) {
        this.hold = hold;
    }

    // ----- credit load -----

    /** Credits the student is currently taking this semester. */
    public int getCreditLoad() {
        return creditLoad;
    }

    /**
     * Sets the starting credit load (for example credits from courses outside this system).
     *
     * @throws IllegalArgumentException if credits is negative
     */
    public void setCreditLoad(int credits) {
        if (credits < 0) {
            throw new IllegalArgumentException("Credit load cannot be negative: " + credits);
        }
        this.creditLoad = credits;
    }

    // ----- enrolled courses (kept in sync by RegistrationSystem) -----

    public Set<String> getEnrolledCourses() {
        return Collections.unmodifiableSet(enrolledCourses);
    }

    void recordEnrollment(Course course) {
        enrolledCourses.add(course.getCode());
        creditLoad += course.getCredits();
    }

    void recordWithdrawal(Course course) {
        enrolledCourses.remove(course.getCode());
        creditLoad -= course.getCredits();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Student)) {
            return false;
        }
        return id.equals(((Student) o).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
