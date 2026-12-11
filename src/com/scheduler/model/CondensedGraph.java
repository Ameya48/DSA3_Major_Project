package com.scheduler.model;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Represents the condensed Directed Acyclic Graph (DAG) where each node
 * corresponds to a Strongly Connected Component (SCC) of the original CourseGraph.
 */
public class CondensedGraph {
    private final List<List<String>> sccs;
    private final Map<String, Integer> courseToComponent;
    private final Map<Integer, Set<Integer>> adjacencyList;

    public CondensedGraph(
            List<List<String>> sccs,
            Map<String, Integer> courseToComponent,
            Map<Integer, Set<Integer>> adjacencyList) {
        this.sccs = Collections.unmodifiableList(sccs);
        this.courseToComponent = Collections.unmodifiableMap(courseToComponent);
        this.adjacencyList = Collections.unmodifiableMap(adjacencyList);
    }

    public int getComponentCount() {
        return sccs.size();
    }

    public List<List<String>> getSccs() {
        return sccs;
    }

    public Map<String, Integer> getCourseToComponent() {
        return courseToComponent;
    }

    public Map<Integer, Set<Integer>> getAdjacencyList() {
        return adjacencyList;
    }
}
