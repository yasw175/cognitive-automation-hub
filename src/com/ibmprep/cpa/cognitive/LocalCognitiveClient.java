package com.ibmprep.cpa.cognitive;

import com.ibmprep.cpa.model.IntentResult;
import com.ibmprep.cpa.model.ProcessDefinition;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic, zero-dependency cognitive engine for offline dev, testing, and fallback.
 * Scores intents using weighted keyword matching and extracts structured entities via regex.
 */
public class LocalCognitiveClient implements CognitiveClient {

    private static final Pattern EMP_ID_PATTERN = Pattern.compile("\\b(EMP\\d{3,6})\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern ERROR_CODE_PATTERN = Pattern.compile("\\b(ERR[-_]?\\d{3,5})\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern URGENCY_PATTERN = Pattern.compile("\\b(urgent|asap|critical|blocked|immediately)\\b", Pattern.CASE_INSENSITIVE);

    private static final Map<String, List<String>> INTENT_KEYWORDS = Map.of(
            "PASSWORD_RESET", List.of("password", "reset", "locked", "login", "credentials", "mfa", "otp", "forgot"),
            "VPN_ACCESS", List.of("vpn", "gateway", "tunnel", "cisco", "anyconnect", "network", "certificate", "remote"),
            "LAPTOP_SOFTWARE", List.of("install", "software", "license", "intellij", "docker", "vscode", "zoom", "laptop"),
            "PAYROLL_LEAVE", List.of("payroll", "salary", "payslip", "leave", "pto", "reimbursement", "hr", "attendance")
    );

    @Override
    public String providerName() {
        return "local-rule-engine-v1";
    }

    @Override
    public IntentResult classify(String rawMessage) {
        long start = System.nanoTime();
        String message = rawMessage == null ? "" : rawMessage.toLowerCase(Locale.ROOT);

        String bestIntent = "UNKNOWN";
        int bestMatches = 0;

        for (Map.Entry<String, List<String>> entry : INTENT_KEYWORDS.entrySet()) {
            int matches = 0;
            for (String kw : entry.getValue()) {
                if (message.contains(kw)) {
                    matches++;
                }
            }
            if (matches > bestMatches) {
                bestMatches = matches;
                bestIntent = entry.getKey();
            }
        }

        double confidence = switch (bestMatches) {
            case 0 -> 0.25;
            case 1 -> 0.68;
            case 2 -> 0.84;
            default -> Math.min(0.97, 0.88 + (bestMatches - 2) * 0.03);
        };

        Map<String, String> entities = extractEntities(rawMessage == null ? "" : rawMessage);
        long latencyMs = Math.max(1L, (System.nanoTime() - start) / 1_000_000L);

        return new IntentResult(bestIntent, round2(confidence), entities, providerName(), latencyMs, Instant.now());
    }

    @Override
    public String draftAgentReply(String message, IntentResult result, ProcessDefinition process) {
        String empRef = result.entities().getOrDefault("employeeId", "team member");
        String firstStep = process.userAssistSteps().isEmpty()
                ? "share a screenshot or error details"
                : process.userAssistSteps().get(0);

        if (result.confidence() >= process.autoResolveThreshold()) {
            return String.format(
                    "Hi %s, I identified this as a %s request (confidence %.0f%%). " +
                    "Our automation workflow can run '%s' right away. Meanwhile, please %s. SLA target: %d mins.",
                    empRef, result.intent(), result.confidence() * 100,
                    process.autoAction(), firstStep, process.slaMinutes()
            );
        }
        return String.format(
                "Hi %s, thanks for reaching out. I tentatively mapped this to %s (confidence %.0f%%), " +
                "so I am routing it to %s for manual verification. Could you confirm any error code and urgency? SLA target: %d mins.",
                empRef, result.intent(), result.confidence() * 100,
                process.escalationQueue(), process.slaMinutes()
        );
    }

    private Map<String, String> extractEntities(String text) {
        Map<String, String> entities = new LinkedHashMap<>();

        Matcher emp = EMP_ID_PATTERN.matcher(text);
        if (emp.find()) {
            entities.put("employeeId", emp.group(1).toUpperCase(Locale.ROOT));
        }
        Matcher err = ERROR_CODE_PATTERN.matcher(text);
        if (err.find()) {
            entities.put("errorCode", err.group(1).toUpperCase(Locale.ROOT));
        }
        Matcher urg = URGENCY_PATTERN.matcher(text);
        if (urg.find()) {
            entities.put("urgency", "HIGH");
        } else {
            entities.put("urgency", "NORMAL");
        }
        return entities;
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
