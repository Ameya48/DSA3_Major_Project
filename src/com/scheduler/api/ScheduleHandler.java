package com.scheduler.api;

import com.scheduler.algo.GraphCondenser;
import com.scheduler.algo.KahnScheduler;
import com.scheduler.algo.TarjanSCC;
import com.scheduler.model.CondensedGraph;
import com.scheduler.model.Course;
import com.scheduler.model.CourseGraph;
import com.scheduler.model.ScheduleResult;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Handles POST /api/schedule requests.
 * Parses courses and prerequisites, runs TarjanSCC -> GraphCondenser -> KahnScheduler,
 * and returns the complete result as JSON.
 */
public class ScheduleHandler implements HttpHandler {

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
            return;
        }

        try {
            String body = readBody(exchange.getRequestBody());
            CourseGraph graph = parseGraph(body);

            TarjanSCC tarjan = new TarjanSCC();
            List<List<String>> sccs = tarjan.findSCCs(graph);

            GraphCondenser condenser = new GraphCondenser();
            CondensedGraph condensed = condenser.condense(graph, sccs);

            KahnScheduler scheduler = new KahnScheduler();
            ScheduleResult result = scheduler.schedule(condensed);

            String json = buildResponseJson(graph, result, tarjan.getTrace(), scheduler.getTrace());
            sendJson(exchange, 200, json);
        } catch (IllegalArgumentException | IllegalStateException e) {
            sendJson(exchange, 400, "{\"error\":\"" + escapeJson(e.getMessage()) + "\"}");
        } catch (Exception e) {
            sendJson(exchange, 500, "{\"error\":\"Internal server error: " + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private CourseGraph parseGraph(String json) {
        CourseGraph graph = new CourseGraph();

        // Extract "courses": [ ... ]
        String coursesBlock = extractArrayBlock(json, "courses");
        if (coursesBlock != null) {
            Pattern objPattern = Pattern.compile("\\{([^}]*)\\}");
            Matcher m = objPattern.matcher(coursesBlock);
            while (m.find()) {
                String obj = m.group(1);
                String id = extractStringField(obj, "id");
                String name = extractStringField(obj, "name");
                Integer credits = extractIntField(obj, "credits");
                if (id != null) {
                    graph.addCourse(new Course(id, name != null ? name : id, credits));
                }
            }
        }

        // Extract "prerequisites": [ ... ]
        String prereqBlock = extractArrayBlock(json, "prerequisites");
        if (prereqBlock != null) {
            Pattern objPattern = Pattern.compile("\\{([^}]*)\\}");
            Matcher m = objPattern.matcher(prereqBlock);
            while (m.find()) {
                String obj = m.group(1);
                String from = extractStringField(obj, "from");
                String to = extractStringField(obj, "to");
                if (from != null && to != null) {
                    graph.addPrerequisite(from, to);
                }
            }
        }

        return graph;
    }

    private String extractArrayBlock(String json, String key) {
        Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL);
        Matcher m = p.matcher(json);
        return m.find() ? m.group(1) : null;
    }

    private String extractStringField(String obj, String key) {
        Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher m = p.matcher(obj);
        return m.find() ? unescapeJson(m.group(1)) : null;
    }

    private Integer extractIntField(String obj, String key) {
        Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*(\\d+)");
        Matcher m = p.matcher(obj);
        return m.find() ? Integer.parseInt(m.group(1)) : null;
    }

    private String buildResponseJson(
            CourseGraph graph,
            ScheduleResult result,
            List<TarjanSCC.TarjanStep> tarjanTrace,
            List<KahnScheduler.KahnStep> kahnTrace) {
        int totalEdges = 0;
        for (Set<String> targets : graph.getAllPrerequisites().values()) {
            totalEdges += targets.size();
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{");

        // Stats
        sb.append("\"stats\":{");
        sb.append("\"totalCourses\":").append(graph.getAllCourses().size()).append(",");
        sb.append("\"totalPrerequisites\":").append(totalEdges).append(",");
        sb.append("\"totalSccs\":").append(result.getSccs().size()).append(",");
        sb.append("\"totalSemesters\":").append(result.getSemesters().size());
        sb.append("},");

        // SCCs
        sb.append("\"sccs\":[");
        List<List<String>> sccs = result.getSccs();
        for (int i = 0; i < sccs.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(stringListToJson(sccs.get(i)));
        }
        sb.append("],");

        // courseToComponent
        sb.append("\"courseToComponent\":{");
        Map<String, Integer> c2c = result.getCondensedGraph().getCourseToComponent();
        int idx = 0;
        for (Map.Entry<String, Integer> e : c2c.entrySet()) {
            if (idx++ > 0) sb.append(",");
            sb.append("\"").append(escapeJson(e.getKey())).append("\":").append(e.getValue());
        }
        sb.append("},");

        // condensedEdges
        sb.append("\"condensedEdges\":[");
        List<String> edgeJsons = new ArrayList<>();
        for (Map.Entry<Integer, Set<Integer>> e : result.getCondensedGraph().getAdjacencyList().entrySet()) {
            for (Integer target : e.getValue()) {
                edgeJsons.add("{\"from\":" + e.getKey() + ",\"to\":" + target + "}");
            }
        }
        sb.append(String.join(",", edgeJsons));
        sb.append("],");

        // topologicalOrder
        sb.append("\"topologicalOrder\":").append(result.getTopologicalOrder().toString()).append(",");

        // semesters
        sb.append("\"semesters\":[");
        List<List<String>> semesters = result.getSemesters();
        for (int i = 0; i < semesters.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(stringListToJson(semesters.get(i)));
        }
        sb.append("],");

        // tarjanTrace
        sb.append("\"tarjanTrace\":[");
        for (int i = 0; i < tarjanTrace.size(); i++) {
            if (i > 0) sb.append(",");
            TarjanSCC.TarjanStep step = tarjanTrace.get(i);
            sb.append("{");
            sb.append("\"action\":\"").append(escapeJson(step.action)).append("\",");
            sb.append("\"currentVertex\":\"").append(escapeJson(step.currentVertex)).append("\",");
            sb.append("\"discoveryTime\":").append(intMapToJson(step.discoveryTime)).append(",");
            sb.append("\"lowLink\":").append(intMapToJson(step.lowLink)).append(",");
            sb.append("\"stack\":").append(stringListToJson(step.stack)).append(",");
            sb.append("\"visited\":").append(stringListToJson(step.visited)).append(",");
            sb.append("\"sccsSoFar\":[");
            for (int j = 0; j < step.sccsSoFar.size(); j++) {
                if (j > 0) sb.append(",");
                sb.append(stringListToJson(step.sccsSoFar.get(j)));
            }
            sb.append("]}");
        }
        sb.append("],");

        // kahnTrace
        sb.append("\"kahnTrace\":[");
        for (int i = 0; i < kahnTrace.size(); i++) {
            if (i > 0) sb.append(",");
            KahnScheduler.KahnStep step = kahnTrace.get(i);
            sb.append("{");
            sb.append("\"action\":\"").append(escapeJson(step.action)).append("\",");
            sb.append("\"semester\":").append(step.semester).append(",");
            sb.append("\"selectedComponent\":").append(step.selectedComponent == null ? "null" : step.selectedComponent).append(",");
            sb.append("\"indegrees\":").append(step.indegrees.toString()).append(",");
            sb.append("\"queue\":").append(step.queue.toString()).append(",");
            sb.append("\"topologicalOrderSoFar\":").append(step.topologicalOrderSoFar.toString());
            sb.append("}");
        }
        sb.append("]");

        sb.append("}");
        return sb.toString();
    }

    private String intMapToJson(Map<String, Integer> map) {
        StringBuilder sb = new StringBuilder("{");
        int i = 0;
        for (Map.Entry<String, Integer> e : map.entrySet()) {
            if (i++ > 0) sb.append(",");
            sb.append("\"").append(escapeJson(e.getKey())).append("\":").append(e.getValue());
        }
        sb.append("}");
        return sb.toString();
    }

    private String stringListToJson(List<String> items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append("\"").append(escapeJson(items.get(i))).append("\"");
        }
        sb.append("]");
        return sb.toString();
    }

    private String readBody(InputStream is) throws IOException {
        return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }

    private void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private String unescapeJson(String s) {
        return s.replace("\\\"", "\"").replace("\\\\", "\\");
    }
}
