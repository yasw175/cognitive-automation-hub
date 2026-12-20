package com.ibmprep.cpa.api;

import com.ibmprep.cpa.model.AssistResponse;
import com.ibmprep.cpa.model.Ticket;
import com.ibmprep.cpa.service.AutomationService;
import com.ibmprep.cpa.service.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Lightweight REST API server built purely on JDK's com.sun.net.httpserver.HttpServer.
 *
 * Endpoints:
 *   GET  /health
 *   GET  /api/processes
 *   GET  /api/tickets
 *   POST /api/tickets        {"employeeId":"EMP101","message":"...","priority":"HIGH"}
 *   POST /api/user-assist    {"message":"..."}
 *   POST /api/agent-assist   {"message":"..."}
 *   GET  /api/metrics
 *   GET  /api/logs
 */
public class ApiServer {

    private final AutomationService service;
    private final int port;
    private HttpServer server;

    public ApiServer(AutomationService service, int port) {
        this.service = service;
        this.port = port;
    }

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(Executors.newFixedThreadPool(8));

        server.createContext("/health", this::handleHealth);
        server.createContext("/api/processes", this::handleProcesses);
        server.createContext("/api/tickets", this::handleTickets);
        server.createContext("/api/user-assist", this::handleUserAssist);
        server.createContext("/api/agent-assist", this::handleAgentAssist);
        server.createContext("/api/metrics", this::handleMetrics);
        server.createContext("/api/logs", this::handleLogs);

        server.start();
        System.out.println("Cognitive Automation Hub running on http://localhost:" + port);
        System.out.println("Active cognitive provider: " + service.activeProvider());
    }

    private void handleHealth(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("provider", service.activeProvider());
        body.put("port", port);
        sendJson(ex, 200, JsonUtil.mapToJson(body));
    }

    private void handleProcesses(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        sendJson(ex, 200, JsonUtil.processesToJson(service.listProcesses()));
    }

    private void handleTickets(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod().toUpperCase();
        if ("GET".equals(method)) {
            sendJson(ex, 200, JsonUtil.ticketsToJson(service.listTickets()));
        } else if ("POST".equals(method)) {
            Map<String, String> payload = JsonUtil.parseFlatJson(readBody(ex));
            String message = payload.getOrDefault("message", "").trim();
            if (message.isEmpty()) {
                sendJson(ex, 400, "{\"error\":\"Field 'message' is required\"}");
                return;
            }
            Ticket created = service.submitTicket(
                    payload.get("employeeId"),
                    message,
                    payload.get("priority")
            );
            sendJson(ex, 201, JsonUtil.ticketToJson(created));
        } else {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
        }
    }

    private void handleUserAssist(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> payload = JsonUtil.parseFlatJson(readBody(ex));
        String message = payload.getOrDefault("message", "").trim();
        if (message.isEmpty()) {
            sendJson(ex, 400, "{\"error\":\"Field 'message' is required\"}");
            return;
        }
        AssistResponse response = service.userAssist(message);
        sendJson(ex, 200, JsonUtil.assistToJson(response));
    }

    private void handleAgentAssist(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, String> payload = JsonUtil.parseFlatJson(readBody(ex));
        String message = payload.getOrDefault("message", "").trim();
        if (message.isEmpty()) {
            sendJson(ex, 400, "{\"error\":\"Field 'message' is required\"}");
            return;
        }
        AssistResponse response = service.agentAssist(message);
        sendJson(ex, 200, JsonUtil.assistToJson(response));
    }

    private void handleMetrics(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        Map<String, Object> metrics = service.computeMetrics();
        String json = "{"
                + "\"totalTickets\":" + metrics.get("totalTickets") + ","
                + "\"autoResolved\":" + metrics.get("autoResolved") + ","
                + "\"escalated\":" + metrics.get("escalated") + ","
                + "\"autoResolutionRatePct\":" + metrics.get("autoResolutionRatePct") + ","
                + "\"avgProcessingTimeMs\":" + metrics.get("avgProcessingTimeMs") + ","
                + "\"intentBreakdown\":" + metrics.get("intentBreakdown")
                + "}";
        sendJson(ex, 200, json);
    }

    private void handleLogs(HttpExchange ex) throws IOException {
        if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            return;
        }
        sendJson(ex, 200, JsonUtil.logsToJson(service.listLogs()));
    }

    private String readBody(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }
}
