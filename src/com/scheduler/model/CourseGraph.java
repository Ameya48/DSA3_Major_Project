package com.scheduler.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Directed graph representation of courses and their prerequisite relationships
 * using an adjacency list.
 *
 * Edge convention: A -> B means Course A must be completed before Course B.
 */
public class CourseGraph {
    private final Map<String, Course> courses = new LinkedHashMap<>();
    private final Map<String, Set<String>> adjacencyList = new LinkedHashMap<>();

    /**
     * Adds a course to the graph.
     *
     * @throws IllegalArgumentException if course is null or its ID already exists.
     */
    public void addCourse(Course course) {
        if (course == null) {
            throw new IllegalArgumentException("Course cannot be null.");
        }
        String id = course.getId();
        if (courses.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate course ID: " + id);
        }
        courses.put(id, course);
        adjacencyList.put(id, new LinkedHashSet<>());
    }

    /**
     * Removes a course and all its incoming and outgoing prerequisite edges.
     *
     * @throws IllegalArgumentException if the course ID does not exist.
     */
    public void removeCourse(String courseId) {
        String id = normalizeId(courseId, "Course ID");
        if (!courses.containsKey(id)) {
            throw new IllegalArgumentException("Course not found: " + id);
        }
        courses.remove(id);
        adjacencyList.remove(id);
        for (Set<String> neighbors : adjacencyList.values()) {
            neighbors.remove(id);
        }
    }

    /**
     * Adds a directed prerequisite edge: prerequisiteId -> courseId.
     * Meaning: prerequisiteId must be completed before courseId.
     *
     * @throws IllegalArgumentException if either course does not exist,
     *                                  if it is a self-dependency, or if the edge already exists.
     */
    public void addPrerequisite(String prerequisiteId, String courseId) {
        String from = normalizeId(prerequisiteId, "Prerequisite ID");
        String to = normalizeId(courseId, "Course ID");

        if (!courses.containsKey(from)) {
            throw new IllegalArgumentException("Prerequisite course not found: " + from);
        }
        if (!courses.containsKey(to)) {
            throw new IllegalArgumentException("Target course not found: " + to);
        }
        if (from.equals(to)) {
            throw new IllegalArgumentException("Self-dependency is not allowed: " + from + " -> " + to);
        }
        Set<String> neighbors = adjacencyList.get(from);
        if (!neighbors.add(to)) {
            throw new IllegalArgumentException("Duplicate prerequisite relationship: " + from + " -> " + to);
        }
    }

    /**
     * Removes a directed prerequisite edge: prerequisiteId -> courseId.
     *
     * @throws IllegalArgumentException if either course does not exist or the edge does not exist.
     */
    public void removePrerequisite(String prerequisiteId, String courseId) {
        String from = normalizeId(prerequisiteId, "Prerequisite ID");
        String to = normalizeId(courseId, "Course ID");

        if (!courses.containsKey(from)) {
            throw new IllegalArgumentException("Prerequisite course not found: " + from);
        }
        if (!courses.containsKey(to)) {
            throw new IllegalArgumentException("Target course not found: " + to);
        }
        Set<String> neighbors = adjacencyList.get(from);
        if (!neighbors.remove(to)) {
            throw new IllegalArgumentException("Prerequisite relationship not found: " + from + " -> " + to);
        }
    }

    /**
     * Retrieves all courses in insertion order.
     */
    public List<Course> getAllCourses() {
        return Collections.unmodifiableList(new ArrayList<>(courses.values()));
    }

    /**
     * Retrieves all prerequisite relationships as an unmodifiable adjacency list
     * where each entry A -> [B, C] means A must be completed before B and C.
     */
    public Map<String, Set<String>> getAllPrerequisites() {
        Map<String, Set<String>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, Set<String>> entry : adjacencyList.entrySet()) {
            copy.put(entry.getKey(), Collections.unmodifiableSet(new LinkedHashSet<>(entry.getValue())));
        }
        return Collections.unmodifiableMap(copy);
    }

    /**
     * Retrieves a single course by ID, or null if not found.
     */
    public Course getCourse(String courseId) {
        if (courseId == null) {
            return null;
        }
        return courses.get(courseId.trim());
    }

    private String normalizeId(String id, String fieldName) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be null or empty.");
        }
        return id.trim();
    }
}
