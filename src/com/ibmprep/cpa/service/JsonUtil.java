package com.ibmprep.cpa.service;

import com.ibmprep.cpa.model.AssistResponse;
import com.ibmprep.cpa.model.ExecutionLog;
import com.ibmprep.cpa.model.ProcessDefinition;
import com.ibmprep.cpa.model.Ticket;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Lightweight, zero-dependency JSON utility for request parsing and response serialization.
 */
public final class JsonUtil {

    private static final Pattern STRING_FIELD_PATTERN =
            Pattern.compile("\"([^\"]+)\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");

    private JsonUtil() {}

    public static Map<String, String> parseFlatJson(String json) {
        Map<String, String> result = new LinkedHashMap<>();
        if (json == null || json.isBlank()) {
            return result;
        }
        Matcher matcher = STRING_FIELD_PATTERN.matcher(json);
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = matcher.group(2)
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
                    .replace("\\n", "\n");
            result.put(key, value);
        }
        return result;
    }

    public static String escape(String value) {
        if (value == null) return "";
        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    public static String q(String value) {
        return "\"" + escape(value) + "\"";
    }

    public static String mapToJson(Map<String, ?> map) {
        return map.entrySet().stream()
                .map(e -> {
                    Object v = e.getValue();
                    String valJson = (v instanceof Number || v instanceof Boolean)
                            ? String.valueOf(v)
                            : q(String.valueOf(v));
                    return q(e.getKey()) + ":" + valJson;
                })
                .collect(Collectors.joining(",", "{", "}"));
    }

    public static String stringListToJson(List<String> list) {
        return list.stream()
                .map(JsonUtil::q)
                .collect(Collectors.joining(",", "[", "]"));
    }

    public static String ticketToJson(Ticket t) {
        return "{"
                + "\"id\":" + q(t.id()) + ","
                + "\"employeeId\":" + q(t.employeeId()) + ","
                + "\"message\":" + q(t.message()) + ","
                + "\"priority\":" + q(t.priority()) + ","
                + "\"status\":" + q(t.status()) + ","
                + "\"intent\":" + q(t.intent()) + ","
                + "\"confidence\":" + t.confidence() + ","
                + "\"resolutionSummary\":" + q(t.resolutionSummary()) + ","
                + "\"assignedQueue\":" + q(t.assignedQueue()) + ","
                + "\"entities\":" + mapToJson(t.entities()) + ","
                + "\"createdAt\":" + q(t.createdAt().toString()) + ","
                + "\"processingTimeMs\":" + t.processingTimeMs()
                + "}";
    }

    public static String ticketsToJson(Collection<Ticket> tickets) {
        return tickets.stream()
                .map(JsonUtil::ticketToJson)
                .collect(Collectors.joining(",", "[", "]"));
    }

    public static String logToJson(ExecutionLog l) {
        return "{"
                + "\"ticketId\":" + q(l.ticketId()) + ","
                + "\"step\":" + q(l.step()) + ","
                + "\"status\":" + q(l.status()) + ","
                + "\"detail\":" + q(l.detail()) + ","
                + "\"durationMs\":" + l.durationMs() + ","
                + "\"timestamp\":" + q(l.timestamp().toString())
                + "}";
    }

    public static String logsToJson(Collection<ExecutionLog> logs) {
        return logs.stream()
                .map(JsonUtil::logToJson)
                .collect(Collectors.joining(",", "[", "]"));
    }

    public static String processToJson(ProcessDefinition p) {
        return "{"
                + "\"intent\":" + q(p.intent()) + ","
                + "\"autoResolveThreshold\":" + p.autoResolveThreshold() + ","
                + "\"autoAction\":" + q(p.autoAction()) + ","
                + "\"escalationQueue\":" + q(p.escalationQueue()) + ","
                + "\"slaMinutes\":" + p.slaMinutes() + ","
                + "\"userAssistSteps\":" + stringListToJson(p.userAssistSteps()) + ","
                + "\"agentAssistChecklist\":" + stringListToJson(p.agentAssistChecklist())
                + "}";
    }

    public static String processesToJson(Collection<ProcessDefinition> processes) {
        return processes.stream()
                .map(JsonUtil::processToJson)
                .collect(Collectors.joining(",", "[", "]"));
    }

    public static String assistToJson(AssistResponse r) {
        return "{"
                + "\"mode\":" + q(r.mode()) + ","
                + "\"intent\":" + q(r.intent()) + ","
                + "\"confidence\":" + r.confidence() + ","
                + "\"autoResolveRecommended\":" + r.autoResolveRecommended() + ","
                + "\"suggestedReply\":" + q(r.suggestedReply()) + ","
                + "\"stepsOrChecklist\":" + stringListToJson(r.stepsOrChecklist()) + ","
                + "\"routingQueue\":" + q(r.routingQueue()) + ","
                + "\"extractedEntities\":" + mapToJson(r.extractedEntities())
                + "}";
    }
}
