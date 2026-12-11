package com.scheduler;

import com.scheduler.api.ScheduleHandler;
import com.scheduler.api.StaticHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;

/**
 * Entry point for the Course Scheduler web application.
 * Starts an embedded HTTP server on port 8080.
 */
public class Main {
    public static void main(String[] args) throws IOException {
        int port = 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/schedule", new ScheduleHandler());
        server.createContext("/", new StaticHandler("web"));
        server.setExecutor(null);
        server.start();
        System.out.println("Course Scheduler server running at http://localhost:" + port);
    }
}
