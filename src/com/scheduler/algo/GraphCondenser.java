package com.scheduler.algo;

import com.scheduler.model.CondensedGraph;
import com.scheduler.model.CourseGraph;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Condenses a directed CourseGraph into a Directed Acyclic Graph (DAG)
 * by collapsing each Strongly Connected Component (SCC) into a single node.
 */
public class GraphCondenser {

    public CondensedGraph condense(CourseGraph graph, List<List<String>> sccs) {
        if (graph == null || sccs == null) {
            throw new IllegalArgumentException("Graph and SCCs must not be null.");
        }

        // 1. Assign a unique component ID (0..k-1) to each SCC and map courses to their SCC ID
        Map<String, Integer> courseToComponent = new LinkedHashMap<>();
        Map<Integer, Set<Integer>> condensedAdj = new LinkedHashMap<>();

        for (int compId = 0; compId < sccs.size(); compId++) {
            condensedAdj.put(compId, new LinkedHashSet<>());
            for (String courseId : sccs.get(compId)) {
                courseToComponent.put(courseId, compId);
            }
        }

        // 2. Iterate through original graph edges; add inter-SCC edges without duplicates
        Map<String, Set<String>> originalAdj = graph.getAllPrerequisites();
        for (Map.Entry<String, Set<String>> entry : originalAdj.entrySet()) {
            int fromComp = courseToComponent.get(entry.getKey());
            for (String targetCourse : entry.getValue()) {
                int toComp = courseToComponent.get(targetCourse);
                // Ignore edges within the same SCC; LinkedHashSet prevents duplicate edges
                if (fromComp != toComp) {
                    condensedAdj.get(fromComp).add(toComp);
                }
            }
        }

        return new CondensedGraph(sccs, courseToComponent, condensedAdj);
    }
}
