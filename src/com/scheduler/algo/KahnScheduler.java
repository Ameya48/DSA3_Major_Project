package com.scheduler.algo;

import com.scheduler.model.CondensedGraph;
import com.scheduler.model.ScheduleResult;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

/**
 * Manual implementation of Kahn's Topological Sorting Algorithm
 * using topological generations for semester-by-semester allocation.
 */
public class KahnScheduler {
    private List<KahnStep> trace;

    /**
     * Snapshot of Kahn's algorithm state at a single execution step.
     */
    public static class KahnStep {
        public final String action;
        public final int semester;
        public final Integer selectedComponent;
        public final List<Integer> indegrees;
        public final List<Integer> queue;
        public final List<Integer> topologicalOrderSoFar;

        public KahnStep(
                String action,
                int semester,
                Integer selectedComponent,
                List<Integer> indegrees,
                List<Integer> queue,
                List<Integer> topologicalOrderSoFar) {
            this.action = action;
            this.semester = semester;
            this.selectedComponent = selectedComponent;
            this.indegrees = indegrees;
            this.queue = queue;
            this.topologicalOrderSoFar = topologicalOrderSoFar;
        }
    }

    public List<KahnStep> getTrace() {
        return trace == null ? List.of() : trace;
    }

    public ScheduleResult schedule(CondensedGraph condensedGraph) {
        if (condensedGraph == null) {
            throw new IllegalArgumentException("CondensedGraph must not be null.");
        }

        int k = condensedGraph.getComponentCount();
        List<List<String>> sccs = condensedGraph.getSccs();
        Map<Integer, Set<Integer>> adj = condensedGraph.getAdjacencyList();

        List<Integer> topologicalOrder = new ArrayList<>();
        List<List<String>> semesters = new ArrayList<>();
        trace = new ArrayList<>();

        if (k == 0) {
            return new ScheduleResult(sccs, condensedGraph, topologicalOrder, semesters);
        }

        // 1. Calculate indegree of every component
        int[] indegree = new int[k];
        for (int u = 0; u < k; u++) {
            for (int v : adj.get(u)) {
                indegree[v]++;
            }
        }

        // 2. Insert all zero-indegree components into the queue
        Queue<Integer> queue = new ArrayDeque<>();
        for (int u = 0; u < k; u++) {
            if (indegree[u] == 0) {
                queue.offer(u);
            }
        }
        recordKahnStep("Initialize zero-indegree queue", 0, null, indegree, queue, topologicalOrder);

        // 3. Process generation by generation (each generation = one semester)
        int semesterNum = 1;
        while (!queue.isEmpty()) {
            int generationSize = queue.size();
            List<String> currentSemester = new ArrayList<>();

            for (int i = 0; i < generationSize; i++) {
                int u = queue.poll();
                topologicalOrder.add(u);

                // Keep all courses belonging to the same SCC in the same semester
                currentSemester.addAll(sccs.get(u));

                // Decrease indegree of adjacent components
                for (int v : adj.get(u)) {
                    indegree[v]--;
                    if (indegree[v] == 0) {
                        queue.offer(v);
                    }
                }
                recordKahnStep(
                        "Assign Bundle " + (u + 1) + " " + sccs.get(u) + " to Semester " + semesterNum,
                        semesterNum,
                        u,
                        indegree,
                        queue,
                        topologicalOrder);
            }
            semesters.add(currentSemester);
            semesterNum++;
        }

        // 4. Validate that every condensed graph node was processed
        if (topologicalOrder.size() != k) {
            throw new IllegalStateException(
                    "Cycle detected in condensed graph: processed "
                            + topologicalOrder.size() + " of " + k + " components.");
        }

        return new ScheduleResult(sccs, condensedGraph, topologicalOrder, semesters);
    }

    private void recordKahnStep(
            String action,
            int semester,
            Integer selectedComponent,
            int[] indegree,
            Queue<Integer> queue,
            List<Integer> topologicalOrder) {
        List<Integer> indegreeList = new ArrayList<>(indegree.length);
        for (int val : indegree) {
            indegreeList.add(val);
        }
        trace.add(new KahnStep(
                action,
                semester,
                selectedComponent,
                indegreeList,
                new ArrayList<>(queue),
                new ArrayList<>(topologicalOrder)));
    }
}
