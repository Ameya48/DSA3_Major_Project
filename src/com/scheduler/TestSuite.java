package com.scheduler;

import com.scheduler.algo.GraphCondenser;
import com.scheduler.algo.KahnScheduler;
import com.scheduler.algo.TarjanSCC;
import com.scheduler.model.CondensedGraph;
import com.scheduler.model.Course;
import com.scheduler.model.CourseGraph;
import com.scheduler.model.ScheduleResult;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Phase 7: Comprehensive test suite covering Tests 1 through 10.
 */
public class TestSuite {
    private static final TarjanSCC tarjan = new TarjanSCC();
    private static final GraphCondenser condenser = new GraphCondenser();
    private static final KahnScheduler scheduler = new KahnScheduler();

    public static void main(String[] args) throws Exception {
        test1BasicSCC();
        test2NormalPrerequisite();
        test3MultipleSCCs();
        test4DisconnectedGraph();
        test5EmptyGraph();
        test6SingleCourse();
        test7CompleteCourseSchedule();
        test8DuplicateEdges();
        test9CourseDeletion();
        test10FrontendBackendIntegration();
        System.out.println("\nALL 10 TESTS PASSED!");
    }

    private static ScheduleResult runPipeline(CourseGraph graph) {
        List<List<String>> sccs = tarjan.findSCCs(graph);
        CondensedGraph condensed = condenser.condense(graph, sccs);
        ScheduleResult result = scheduler.schedule(condensed);
        validateInvariants(graph, result);
        return result;
    }

    private static void validateInvariants(CourseGraph graph, ScheduleResult result) {
        Map<String, Integer> courseSem = new HashMap<>();
        List<List<String>> semesters = result.getSemesters();
        for (int s = 0; s < semesters.size(); s++) {
            for (String c : semesters.get(s)) {
                if (courseSem.containsKey(c)) {
                    throw new AssertionError("Duplicate course in schedule: " + c);
                }
                courseSem.put(c, s);
            }
        }
        if (courseSem.size() != graph.getAllCourses().size()) {
            throw new AssertionError("Course count mismatch.");
        }
        for (List<String> scc : result.getSccs()) {
            int sem = courseSem.get(scc.get(0));
            for (String c : scc) {
                if (courseSem.get(c) != sem) {
                    throw new AssertionError("SCC split: " + scc);
                }
            }
        }
        Map<String, Integer> c2c = result.getCondensedGraph().getCourseToComponent();
        for (Map.Entry<String, Set<String>> e : graph.getAllPrerequisites().entrySet()) {
            for (String v : e.getValue()) {
                if (!c2c.get(e.getKey()).equals(c2c.get(v))) {
                    if (courseSem.get(e.getKey()) >= courseSem.get(v)) {
                        throw new AssertionError("Prerequisite violated: " + e.getKey() + " -> " + v);
                    }
                }
            }
        }
        Set<Integer> processed = new HashSet<>(result.getTopologicalOrder());
        if (processed.size() != result.getCondensedGraph().getComponentCount()) {
            throw new AssertionError("Not all condensed nodes processed.");
        }
    }

    private static void test1BasicSCC() {
        CourseGraph g = new CourseGraph();
        g.addCourse(new Course("A", "A"));
        g.addCourse(new Course("B", "B"));
        g.addPrerequisite("A", "B");
        g.addPrerequisite("B", "A");
        ScheduleResult r = runPipeline(g);
        if (r.getSccs().size() != 1 || r.getSemesters().size() != 1) {
            throw new AssertionError("Test 1 failed");
        }
        System.out.println("[PASS] TEST 1: BASIC SCC -> " + r.getSccs());
    }

    private static void test2NormalPrerequisite() {
        CourseGraph g = new CourseGraph();
        g.addCourse(new Course("A", "A"));
        g.addCourse(new Course("B", "B"));
        g.addPrerequisite("A", "B");
        ScheduleResult r = runPipeline(g);
        if (r.getSemesters().size() != 2 || !r.getSemesters().get(0).equals(List.of("A")) || !r.getSemesters().get(1).equals(List.of("B"))) {
            throw new AssertionError("Test 2 failed");
        }
        System.out.println("[PASS] TEST 2: NORMAL PREREQUISITE -> " + r.getSemesters());
    }

    private static void test3MultipleSCCs() {
        CourseGraph g = new CourseGraph();
        g.addCourse(new Course("A", "A"));
        g.addCourse(new Course("B", "B"));
        g.addCourse(new Course("C", "C"));
        g.addCourse(new Course("D", "D"));
        g.addPrerequisite("A", "B");
        g.addPrerequisite("B", "A");
        g.addPrerequisite("C", "D");
        g.addPrerequisite("D", "C");
        ScheduleResult r = runPipeline(g);
        if (r.getSccs().size() != 2) {
            throw new AssertionError("Test 3 failed");
        }
        System.out.println("[PASS] TEST 3: MULTIPLE SCCs -> " + r.getSccs());
    }

    private static void test4DisconnectedGraph() {
        CourseGraph g = new CourseGraph();
        g.addCourse(new Course("A", "A"));
        g.addCourse(new Course("B", "B"));
        g.addCourse(new Course("C", "C"));
        g.addPrerequisite("A", "B");
        ScheduleResult r = runPipeline(g);
        if (r.getSccs().size() != 3 || r.getSemesters().size() != 2) {
            throw new AssertionError("Test 4 failed");
        }
        System.out.println("[PASS] TEST 4: DISCONNECTED GRAPH -> " + r.getSemesters());
    }

    private static void test5EmptyGraph() {
        CourseGraph g = new CourseGraph();
        ScheduleResult r = runPipeline(g);
        if (!r.getSccs().isEmpty() || !r.getSemesters().isEmpty()) {
            throw new AssertionError("Test 5 failed");
        }
        System.out.println("[PASS] TEST 5: EMPTY GRAPH -> " + r.getSemesters());
    }

    private static void test6SingleCourse() {
        CourseGraph g = new CourseGraph();
        g.addCourse(new Course("CS101", "Intro CS"));
        ScheduleResult r = runPipeline(g);
        if (r.getSccs().size() != 1 || r.getSemesters().size() != 1) {
            throw new AssertionError("Test 6 failed");
        }
        System.out.println("[PASS] TEST 6: SINGLE COURSE -> " + r.getSccs());
    }

    private static void test7CompleteCourseSchedule() {
        CourseGraph g = new CourseGraph();
        g.addCourse(new Course("Physics I", "Physics I"));
        g.addCourse(new Course("Physics Lab", "Physics Lab"));
        g.addCourse(new Course("Physics II", "Physics II"));
        g.addCourse(new Course("Mathematics I", "Mathematics I"));
        g.addCourse(new Course("Mathematics II", "Mathematics II"));
        g.addPrerequisite("Physics I", "Physics Lab");
        g.addPrerequisite("Physics Lab", "Physics I");
        g.addPrerequisite("Physics Lab", "Physics II");
        g.addPrerequisite("Mathematics I", "Mathematics II");
        ScheduleResult r = runPipeline(g);
        if (r.getSccs().size() != 4 || r.getSemesters().size() != 2) {
            throw new AssertionError("Test 7 failed");
        }
        System.out.println("[PASS] TEST 7: COMPLETE COURSE SCHEDULE -> " + r.getSemesters());
    }

    private static void test8DuplicateEdges() {
        CourseGraph g = new CourseGraph();
        g.addCourse(new Course("A", "A"));
        g.addCourse(new Course("B", "B"));
        g.addPrerequisite("A", "B");
        boolean rejected = false;
        try {
            g.addPrerequisite("A", "B");
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        if (!rejected) {
            throw new AssertionError("Test 8 failed: duplicate edge was not rejected");
        }
        ScheduleResult r = runPipeline(g);
        if (r.getSemesters().size() != 2) {
            throw new AssertionError("Test 8 failed");
        }
        System.out.println("[PASS] TEST 8: DUPLICATE EDGES -> rejected & indegree unaffected");
    }

    private static void test9CourseDeletion() {
        CourseGraph g = new CourseGraph();
        g.addCourse(new Course("A", "A"));
        g.addCourse(new Course("B", "B"));
        g.addCourse(new Course("C", "C"));
        g.addPrerequisite("A", "B");
        g.addPrerequisite("B", "C");
        g.removeCourse("B");
        if (!g.getAllPrerequisites().get("A").isEmpty() || g.getAllCourses().size() != 2) {
            throw new AssertionError("Test 9 failed: edges not cleaned up");
        }
        ScheduleResult r = runPipeline(g);
        if (r.getSemesters().size() != 1) {
            throw new AssertionError("Test 9 failed");
        }
        System.out.println("[PASS] TEST 9: COURSE DELETION -> " + r.getSemesters());
    }

    private static void test10FrontendBackendIntegration() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest getReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/"))
                .GET()
                .build();
        HttpResponse<String> getRes = client.send(getReq, HttpResponse.BodyHandlers.ofString());
        if (getRes.statusCode() != 200 || !getRes.body().contains("Course Scheduler")) {
            throw new AssertionError("Test 10 GET / failed: " + getRes.statusCode());
        }

        String payload = "{\"courses\":[{\"id\":\"A\",\"name\":\"A\"},{\"id\":\"B\",\"name\":\"B\"}],\"prerequisites\":[{\"from\":\"A\",\"to\":\"B\"}]}";
        HttpRequest postReq = HttpRequest.newBuilder()
                .uri(URI.create("http://localhost:8080/api/schedule"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();
        HttpResponse<String> postRes = client.send(postReq, HttpResponse.BodyHandlers.ofString());
        if (postRes.statusCode() != 200 || !postRes.body().contains("\"totalSemesters\":2")) {
            throw new AssertionError("Test 10 POST /api/schedule failed: " + postRes.body());
        }
        System.out.println("[PASS] TEST 10: FRONTEND-BACKEND INTEGRATION -> HTTP 200 OK");
    }
}
