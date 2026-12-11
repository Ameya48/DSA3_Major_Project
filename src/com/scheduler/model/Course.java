package com.scheduler.model;

import java.util.Objects;

/**
 * Represents a university course with an ID, name, and optional credit count.
 */
public class Course {
    private final String id;
    private final String name;
    private final Integer credits;

    public Course(String id, String name) {
        this(id, name, null);
    }

    public Course(String id, String name, Integer credits) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Course ID must not be null or empty.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Course name must not be null or empty.");
        }
        if (credits != null && credits < 0) {
            throw new IllegalArgumentException("Course credits cannot be negative.");
        }
        this.id = id.trim();
        this.name = name.trim();
        this.credits = credits;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Integer getCredits() {
        return credits;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Course)) return false;
        Course course = (Course) o;
        return id.equals(course.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        if (credits != null) {
            return id + " (" + name + ", " + credits + " credits)";
        }
        return id + " (" + name + ")";
    }
}
