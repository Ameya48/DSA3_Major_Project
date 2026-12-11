package com.scheduler.model;

import java.util.Collections;
import java.util.List;

/**
 * Holds the complete scheduling output: SCCs, condensed DAG,
 * topological order of component IDs, and semester-by-semester course allocation.
 */
public class ScheduleResult {
    private final List<List<String>> sccs;
    private final CondensedGraph condensedGraph;
    private final List<Integer> topologicalOrder;
    private final List<List<String>> semesters;

    public ScheduleResult(
            List<List<String>> sccs,
            CondensedGraph condensedGraph,
            List<Integer> topologicalOrder,
            List<List<String>> semesters) {
        this.sccs = Collections.unmodifiableList(sccs);
        this.condensedGraph = condensedGraph;
        this.topologicalOrder = Collections.unmodifiableList(topologicalOrder);
        this.semesters = Collections.unmodifiableList(semesters);
    }

    public List<List<String>> getSccs() {
        return sccs;
    }

    public CondensedGraph getCondensedGraph() {
        return condensedGraph;
    }

    public List<Integer> getTopologicalOrder() {
        return topologicalOrder;
    }

    public List<List<String>> getSemesters() {
        return semesters;
    }
}
