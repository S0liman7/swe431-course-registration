package com.swe431.registration;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A course with a fixed capacity, a list of prerequisites and a first-in-first-out waitlist.
 *
 * <p>Seats and the waitlist are changed only through {@link RegistrationSystem}, so the
 * mutators below are package-private.
 */
public class Course {

    public static final int DEFAULT_WAITLIST_LIMIT = 3;

    private final String code;
    private final String title;
    private final int credits;
    private final int capacity;
    private final int waitlistLimit;
    private final Set<String> prerequisites = new LinkedHashSet<>();
    private final List<Student> enrolled = new ArrayList<>();
    private final Deque<Student> waitlist = new ArrayDeque<>();

    public Course(String code, String title, int credits, int capacity) {
        this(code, title, credits, capacity, DEFAULT_WAITLIST_LIMIT);
    }

    /**
     * @throws IllegalArgumentException if the code is invalid, the title is blank,
     *         credits &lt; 1, capacity &lt; 1 or waitlistLimit &lt; 0
     */
    public Course(String code, String title, int credits, int capacity, int waitlistLimit) {
        this.code = Validator.requireValidCourseCode(code);
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Course title must not be blank");
        }
        if (credits < 1) {
            throw new IllegalArgumentException("Credits must be at least 1: " + credits);
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("Capacity must be at least 1: " + capacity);
        }
        if (waitlistLimit < 0) {
            throw new IllegalArgumentException("Waitlist limit cannot be negative: " + waitlistLimit);
        }
        this.title = title;
        this.credits = credits;
        this.capacity = capacity;
        this.waitlistLimit = waitlistLimit;
    }

    /**
     * Adds a prerequisite course code. Returns {@code this} so calls can be chained.
     *
     * @throws IllegalArgumentException if the code is invalid or is this course itself
     */
    public Course addPrerequisite(String courseCode) {
        Validator.requireValidCourseCode(courseCode);
        if (courseCode.equals(code)) {
            throw new IllegalArgumentException("A course cannot be its own prerequisite: " + code);
        }
        prerequisites.add(courseCode);
        return this;
    }

    public String getCode() {
        return code;
    }

    public String getTitle() {
        return title;
    }

    public int getCredits() {
        return credits;
    }

    public int getCapacity() {
        return capacity;
    }

    public int getWaitlistLimit() {
        return waitlistLimit;
    }

    public Set<String> getPrerequisites() {
        return Collections.unmodifiableSet(prerequisites);
    }

    // ===================== AREA 3 - capacity =====================

    public boolean hasFreeSeat() {
        // REGRESSION FIX: this used to be "enrolled.size() <= capacity", which let
        // capacity + 1 students in. Caught by
        // CapacityAndDuplicateTest.regressionStudentBeyondCapacityIsNotEnrolled().
        return enrolled.size() < capacity;
    }

    public boolean isFull() {
        return !hasFreeSeat();
    }

    public int getAvailableSeats() {
        return capacity - enrolled.size();
    }

    public int getEnrolledCount() {
        return enrolled.size();
    }

    public boolean isEnrolled(Student student) {
        return enrolled.contains(student);
    }

    public List<Student> getEnrolledStudents() {
        return Collections.unmodifiableList(enrolled);
    }

    void addStudent(Student student) {
        enrolled.add(student);
    }

    void removeStudent(Student student) {
        enrolled.remove(student);
    }

    // ===================== AREA 5 - waitlist =====================

    public boolean isWaitlisted(Student student) {
        return waitlist.contains(student);
    }

    public boolean waitlistHasRoom() {
        return waitlist.size() < waitlistLimit;
    }

    public int getWaitlistSize() {
        return waitlist.size();
    }

    /** @return 1-based position in the waitlist, or -1 if the student is not on it */
    public int getWaitlistPosition(Student student) {
        int position = 1;
        for (Student s : waitlist) {
            if (s.equals(student)) {
                return position;
            }
            position++;
        }
        return -1;
    }

    /** @return a read-only snapshot of the waitlist, first in line first */
    public List<Student> getWaitlist() {
        return Collections.unmodifiableList(new ArrayList<>(waitlist));
    }

    void addToWaitlist(Student student) {
        waitlist.addLast(student);
    }

    /** Removes and returns the first student in line, or null if the waitlist is empty. */
    Student pollWaitlist() {
        return waitlist.pollFirst();
    }

    boolean removeFromWaitlist(Student student) {
        return waitlist.remove(student);
    }

    @Override
    public String toString() {
        return code + " " + title + " [" + enrolled.size() + "/" + capacity
                + ", waitlist " + waitlist.size() + "/" + waitlistLimit + "]";
    }
}
