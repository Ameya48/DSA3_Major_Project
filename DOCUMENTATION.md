# Course Scheduler Using Tarjan’s Strongly Connected Components and Topological Sorting

## 1. Introduction
In university degree programs, students must plan which courses to take each semester. Some courses have **prerequisites** (for example, Mathematics I must be completed before Mathematics II), while other courses have **co-requisites** (for example, Physics I and Physics Lab must be taken together in the same semester).

This DSA-3 project models the university course plan as a **directed graph** and uses **Tarjan’s Strongly Connected Components (SCC) algorithm**, **Graph Condensation**, and **Kahn’s Topological Sorting algorithm** to automatically generate a valid semester-by-semester course schedule.

---

## 2. Problem Statement
Given a set of courses and their prerequisite/co-requisite relationships:
- An edge `A -> B` means **Course A must be completed before Course B**.
- Mutually dependent courses (`A -> B` and `B -> A`) are **co-requisites** and must be taken together in the same semester.
- Standard topological sorting cannot run directly on a graph that contains cycles (such as co-requisites).

**Example:**
- `Physics I` and `Physics Lab` must be taken together (`Physics I <-> Physics Lab`).
- `Physics II` requires both `Physics I` and `Physics Lab`.
- `Mathematics II` requires `Mathematics I`.

---

## 3. Objectives
1. Represent courses and prerequisite relationships using a **Directed Graph (Adjacency List)**.
2. Detect all **Strongly Connected Components (SCCs)** manually using **Tarjan’s Algorithm**.
3. Collapse each SCC into a single bundle node to form a **Condensed Directed Acyclic Graph (DAG)**.
4. Topologically sort the condensed DAG manually using **Kahn’s Algorithm**.
5. Allocate courses into **semesters** using topological generations so that no SCC is split and all prerequisites are respected.
6. Provide a clean **Web Dashboard** and **Interactive Algorithm Visualization** powered by the Java backend.

---

## 4. Existing System
- Manual course planning using spreadsheets or paper checklists is error-prone when prerequisite chains grow large.
- Standard topological sort tools fail when co-requisites create cycles in the dependency graph.

---

## 5. Proposed System
The proposed system:
1. Accepts courses and directed prerequisite edges (`A -> B`).
2. Validates inputs (rejects duplicate courses, self-dependencies, invalid references, and duplicate edges).
3. Runs **Tarjan’s SCC algorithm** in Java to group co-requisites into bundles.
4. Runs **Graph Condensation** to convert the graph into a DAG.
5. Runs **Kahn’s Topological Sort** level-by-level to assign bundles to semesters.
6. Displays the results and step-by-step execution trace in a web dashboard.

---

## 6. Technology Stack
- **Backend:** Java 21 (Standard JDK only — zero external libraries)
- **HTTP Server:** `com.sun.net.httpserver.HttpServer` (built into JDK)
- **Frontend:** HTML5, CSS3, Vanilla JavaScript, SVG (for interactive graphs)

---

## 7. Data Structures Used
| Data Structure | Purpose |
| :--- | :--- |
| `LinkedHashMap<String, Course>` | Stores courses by ID in insertion order (`CourseGraph`) |
| `LinkedHashMap<String, Set<String>>` | Adjacency list for directed prerequisite edges (`CourseGraph`) |
| `int[] discoveryTime`, `int[] lowLink` | Tracks DFS discovery order and lowest reachable ancestor (`TarjanSCC`) |
| `boolean[] onStack`, `Deque<Integer>` | Tracks active vertices in the DFS stack (`TarjanSCC`) |
| `Map<String, Integer>` | Maps each course ID to its SCC component ID (`CondensedGraph`) |
| `int[] indegree`, `Queue<Integer>` | Tracks incoming edges and zero-indegree components (`KahnScheduler`) |

---

## 8. Algorithms Used
1. **Tarjan’s Strongly Connected Components Algorithm** (`TarjanSCC.java`)
2. **Graph Condensation** (`GraphCondenser.java`)
3. **Kahn’s Topological Sorting Algorithm** (`KahnScheduler.java`)

---

## 9. System Architecture
```text
Browser (web/index.html, app.js, style.css)
        |
        |  POST /api/schedule (JSON: courses + prerequisites)
        v
Java HttpServer (Main.java)
        |
        +--> StaticHandler.java  (serves web/ files)
        +--> ScheduleHandler.java
                |
                +--> CourseGraph (Adjacency List)
                +--> TarjanSCC (Finds SCCs + records trace)
                +--> GraphCondenser (Builds Condensed DAG)
                +--> KahnScheduler (Topological generations + records trace)
```

---

## 10. Graph Representation
In `CourseGraph.java`, the graph is stored as an adjacency list:
- `courses`: `Map<String, Course>`
- `adjacencyList`: `Map<String, Set<String>>`
- **Edge Direction:** `addPrerequisite(A, B)` adds `B` to `adjacencyList.get(A)`, representing `A -> B` (A must be completed before B).
- **Validation:** Prevents null/blank IDs, duplicate courses, self-loops (`A -> A`), missing course references, and duplicate edges.

---

## 11. Tarjan’s Algorithm Explanation
**Why Tarjan’s Algorithm is appropriate:**
- It finds all SCCs in a **single DFS pass** in $O(V + E)$ time, unlike Kosaraju’s algorithm which requires two DFS passes and a transposed graph.
- It naturally groups mutually dependent co-requisite courses into one SCC.

**Step-by-step:**
1. Initialize `discoveryTime[]` to `-1` (unvisited) and `timer = 0`.
2. For each unvisited vertex `u`, start DFS:
   - Set `discoveryTime[u] = lowLink[u] = timer++`.
   - Push `u` onto `stack` and set `onStack[u] = true`.
3. For each neighbor `v` of `u`:
   - If `v` is unvisited (`discoveryTime[v] == -1`): recurse `dfs(v)`, then `lowLink[u] = min(lowLink[u], lowLink[v])`.
   - Else if `onStack[v]` is true: `lowLink[u] = min(lowLink[u], discoveryTime[v])`.
   - Else: ignore `v` (it belongs to an already completed SCC).
4. If `lowLink[u] == discoveryTime[u]`, `u` is the root of an SCC. Pop vertices from `stack` until `u` is popped; all popped vertices form one SCC.

---

## 12. Graph Condensation
In `GraphCondenser.java`:
1. Each SCC is assigned a unique component ID `0..k-1`.
2. Every course is mapped to its component ID (`courseToComponent`).
3. For every edge `u -> v` in the original graph:
   - If `comp(u) != comp(v)`, add edge `comp(u) -> comp(v)` to the condensed graph.
   - If `comp(u) == comp(v)`, ignore it (intra-SCC edge).
   - `LinkedHashSet` prevents duplicate edges.
4. Because all cycles are collapsed into single nodes, the condensed graph is guaranteed to be a **DAG**.

---

## 13. Topological Sorting
In `KahnScheduler.java`:
1. Compute `indegree[u]` for every component `u` in the condensed DAG.
2. Enqueue all components with `indegree == 0`.
3. Repeatedly dequeue a component `u`, add it to `topologicalOrder`, and decrement `indegree[v]` for each neighbor `v`. If `indegree[v] == 0`, enqueue `v`.
4. Verify `topologicalOrder.size() == k` (all condensed nodes processed).

---

## 14. Semester Allocation Logic
Using **topological generations**:
- At the start of each `while (!queue.isEmpty())` iteration, `generationSize = queue.size()` represents all bundles whose prerequisites are currently satisfied.
- All `generationSize` bundles are assigned to the **same semester**.
- All courses within an SCC bundle are added together to that semester, so co-requisites are never separated.

---

## 15. Algorithm Pseudocode

### Tarjan’s SCC
```text
function TARJAN(G):
    timer = 0
    for each vertex u in G:
        if disc[u] == -1:
            DFS(u)

function DFS(u):
    disc[u] = low[u] = timer++
    stack.push(u); onStack[u] = true
    for each neighbor v of u:
        if disc[v] == -1:
            DFS(v)
            low[u] = min(low[u], low[v])
        else if onStack[v]:
            low[u] = min(low[u], disc[v])
    if low[u] == disc[u]:
        scc = []
        repeat:
            w = stack.pop(); onStack[w] = false
            scc.add(w)
        until w == u
        sccs.add(scc)
```

### Kahn’s Topological Sort (with Semesters)
```text
function KAHN_SCHEDULE(CondensedDAG):
    compute indegree[0..k-1]
    queue = all u where indegree[u] == 0
    while queue is not empty:
        size = queue.size()
        semester = []
        for i = 1 to size:
            u = queue.dequeue()
            semester.addAll(SCC[u])
            for each neighbor v of u:
                indegree[v]--
                if indegree[v] == 0:
                    queue.enqueue(v)
        semesters.add(semester)
```

---

## 16. Time Complexity
| Algorithm | Time Complexity | Explanation |
| :--- | :--- | :--- |
| **Tarjan’s SCC** | $O(V + E)$ | Each vertex and edge is visited once during DFS. |
| **Graph Condensation** | $O(V + E)$ | Iterates over all vertices and edges once. |
| **Kahn’s Topological Sort** | $O(V_c + E_c) \le O(V + E)$ | Processes each condensed node and edge once. |
| **Overall Pipeline** | **$O(V + E)$** | Linear in the number of courses and prerequisites. |

---

## 17. Space Complexity
| Component | Space Complexity |
| :--- | :--- |
| **CourseGraph** | $O(V + E)$ for vertices and adjacency lists |
| **TarjanSCC** | $O(V)$ for `discoveryTime`, `lowLink`, `onStack`, and `stack` |
| **CondensedGraph & KahnScheduler** | $O(V + E)$ |
| **Overall** | **$O(V + E)$** |

---

## 18. Dry Run with Example
**Input:**
- Courses: `Physics I`, `Physics Lab`, `Physics II`, `Mathematics I`, `Mathematics II`
- Edges: `Physics I -> Physics Lab`, `Physics Lab -> Physics I`, `Physics Lab -> Physics II`, `Mathematics I -> Mathematics II`

**Tarjan’s SCC Output:**
- Component 0: `[Physics II]`
- Component 1: `[Physics Lab, Physics I]`
- Component 2: `[Mathematics II]`
- Component 3: `[Mathematics I]`

**Condensed DAG:**
- `1 -> 0`, `3 -> 2`
- Indegrees: `0: 1`, `1: 0`, `2: 1`, `3: 0`

**Kahn’s Semester Allocation:**
- **Semester 1** (indegree 0: Components `1, 3`): `Physics Lab, Physics I, Mathematics I`
- **Semester 2** (newly indegree 0: Components `0, 2`): `Physics II, Mathematics II`

---

## 19. Test Cases
All 10 automated tests in `src/com/scheduler/TestSuite.java` passed:
1. **Basic SCC (`A <-> B`):** `[[B, A]]` — PASS
2. **Normal Prerequisite (`A -> B`):** `[[A], [B]]` — PASS
3. **Multiple SCCs (`A <-> B`, `C <-> D`):** `[[B, A], [D, C]]` — PASS
4. **Disconnected Graph (`A -> B`, `C`):** `[[A, C], [B]]` — PASS
5. **Empty Graph:** `[]` — PASS
6. **Single Course (`CS101`):** `[[CS101]]` — PASS
7. **Complete Course Schedule (Physics & Math):** `[[Physics Lab, Physics I, Mathematics I], [Physics II, Mathematics II]]` — PASS
8. **Duplicate Edges:** Rejected with `IllegalArgumentException`; indegree unaffected — PASS
9. **Course Deletion:** Removing `B` cleans up edges; `[[A, C]]` — PASS
10. **Frontend–Backend Integration (`GET /`, `POST /api/schedule`):** HTTP 200 OK — PASS

---

## 20. Screenshots of the Actual Application
*Note: Browser screenshots are not included because Chrome remote debugging was not enabled in the environment during verification. The live HTTP server (`http://localhost:8080`) and `POST /api/schedule` endpoint were verified directly via `TestSuite.java` and `curl`.*

---

## 21. Results and Observations
- Co-requisite courses (`Physics I` and `Physics Lab`) were accurately grouped into a single SCC and scheduled together in Semester 1.
- Dependent courses (`Physics II` and `Mathematics II`) were scheduled in Semester 2.
- The interactive visualization trace (`tarjanTrace` and `kahnTrace`) matches the exact Java execution state.

---

## 22. Limitations
- **No Persistent Storage:** Course data is stored in browser memory and resets on page reload.
- **Cycle Interpretation:** All cycles are treated as co-requisites; accidental circular prerequisites are grouped into an SCC rather than rejected as errors.

---

## 23. Conclusion
This project demonstrates how **Tarjan’s Strongly Connected Components algorithm**, **Graph Condensation**, and **Kahn’s Topological Sorting** work together in $O(V + E)$ time to solve real-world university course scheduling with both prerequisites and co-requisites.
