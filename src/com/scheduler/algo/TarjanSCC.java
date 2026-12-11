package com.scheduler.algo;

import com.scheduler.model.Course;
import com.scheduler.model.CourseGraph;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Manual implementation of Tarjan's Strongly Connected Components (SCC) algorithm.
 *
 * Time Complexity: O(V + E)
 * Space Complexity: O(V)
 */
public class TarjanSCC {
    private int[] discoveryTime;
    private int[] lowLink;
    private boolean[] onStack;
    private Deque<Integer> stack;
    private int timer;

    private List<String> indexToId;
    private Map<String, Integer> idToIndex;
    private Map<String, Set<String>> adjacencyList;
    private List<List<String>> sccs;
    private List<TarjanStep> trace;

    /**
     * Snapshot of Tarjan's algorithm state at a single execution step.
     */
    public static class TarjanStep {
        public final String action;
        public final String currentVertex;
        public final Map<String, Integer> discoveryTime;
        public final Map<String, Integer> lowLink;
        public final List<String> stack;
        public final List<String> visited;
        public final List<List<String>> sccsSoFar;

        public TarjanStep(
                String action,
                String currentVertex,
                Map<String, Integer> discoveryTime,
                Map<String, Integer> lowLink,
                List<String> stack,
                List<String> visited,
                List<List<String>> sccsSoFar) {
            this.action = action;
            this.currentVertex = currentVertex;
            this.discoveryTime = discoveryTime;
            this.lowLink = lowLink;
            this.stack = stack;
            this.visited = visited;
            this.sccsSoFar = sccsSoFar;
        }
    }

    public List<TarjanStep> getTrace() {
        return trace == null ? List.of() : trace;
    }

    /**
     * Finds all Strongly Connected Components in the given directed CourseGraph.
     *
     * @param graph the directed course graph
     * @return list of SCCs, where each SCC is a list of course IDs
     */
    public List<List<String>> findSCCs(CourseGraph graph) {
        if (graph == null) {
            throw new IllegalArgumentException("Graph cannot be null.");
        }

        List<Course> courses = graph.getAllCourses();
        int n = courses.size();
        sccs = new ArrayList<>();
        trace = new ArrayList<>();
        if (n == 0) {
            return sccs;
        }

        // Map course IDs to integer indices 0..n-1 for array-backed state
        indexToId = new ArrayList<>(n);
        idToIndex = new LinkedHashMap<>(n);
        for (int i = 0; i < n; i++) {
            String id = courses.get(i).getId();
            indexToId.add(id);
            idToIndex.put(id, i);
        }

        adjacencyList = graph.getAllPrerequisites();
        discoveryTime = new int[n];
        lowLink = new int[n];
        onStack = new boolean[n];
        stack = new ArrayDeque<>();
        timer = 0;

        Arrays.fill(discoveryTime, -1); // -1 indicates unvisited

        // Visit every unvisited vertex to handle disconnected components
        for (int u = 0; u < n; u++) {
            if (discoveryTime[u] == -1) {
                dfs(u);
            }
        }

        return sccs;
    }

    private void dfs(int u) {
        // 1. Assign discovery time and initial low-link value
        discoveryTime[u] = timer;
        lowLink[u] = timer;
        timer++;

        // 2. Push vertex onto the DFS stack and mark as onStack
        stack.push(u);
        onStack[u] = true;
        String uId = indexToId.get(u);
        recordStep("Visit " + uId + " (disc=" + discoveryTime[u] + ", low=" + lowLink[u] + ")", uId);

        // 3. Explore all adjacent vertices
        Set<String> neighbors = adjacencyList.get(uId);
        if (neighbors != null) {
            for (String vId : neighbors) {
                int v = idToIndex.get(vId);

                if (discoveryTime[v] == -1) {
                    // Tree edge: v is unvisited -> recurse and propagate low-link
                    dfs(v);
                    lowLink[u] = Math.min(lowLink[u], lowLink[v]);
                    recordStep("Return to " + uId + " from " + vId + " -> lowLink[" + uId + "]=" + lowLink[u], uId);
                } else if (onStack[v]) {
                    // Back/cross edge to a vertex still on the stack -> update low-link with discoveryTime[v]
                    lowLink[u] = Math.min(lowLink[u], discoveryTime[v]);
                    recordStep("Back edge " + uId + " -> " + vId + " (on stack) -> lowLink[" + uId + "]=" + lowLink[u], uId);
                }
                // If v is already visited and not onStack, it belongs to a completed SCC -> ignore
            }
        }

        // 4. If u is the root of an SCC, pop vertices until u is removed
        if (lowLink[u] == discoveryTime[u]) {
            List<String> component = new ArrayList<>();
            while (true) {
                int w = stack.pop();
                onStack[w] = false;
                component.add(indexToId.get(w));
                if (w == u) {
                    break;
                }
            }
            sccs.add(component);
            recordStep("Root " + uId + " (low == disc) -> Popped SCC " + component, uId);
        }
    }

    private void recordStep(String action, String currentVertex) {
        Map<String, Integer> discMap = new LinkedHashMap<>();
        Map<String, Integer> lowMap = new LinkedHashMap<>();
        List<String> visitedList = new ArrayList<>();
        for (int i = 0; i < indexToId.size(); i++) {
            String id = indexToId.get(i);
            discMap.put(id, discoveryTime[i]);
            lowMap.put(id, lowLink[i]);
            if (discoveryTime[i] != -1) {
                visitedList.add(id);
            }
        }
        List<String> stackList = new ArrayList<>();
        for (int idx : stack) {
            stackList.add(0, indexToId.get(idx));
        }
        List<List<String>> sccsCopy = new ArrayList<>();
        for (List<String> comp : sccs) {
            sccsCopy.add(new ArrayList<>(comp));
        }
        trace.add(new TarjanStep(action, currentVertex, discMap, lowMap, stackList, visitedList, sccsCopy));
    }
}
