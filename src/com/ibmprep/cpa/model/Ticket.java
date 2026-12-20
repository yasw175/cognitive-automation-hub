package com.ibmprep.cpa.model;

import java.time.Instant;
import java.util.Map;

/**
 * Core ticket entity tracked across cognitive classification, orchestration, and resolution.
 */
public record Ticket(
        String id,
        String employeeId,
        String message,
        String priority,
        String status,            // AUTO_RESOLVED | ESCALATED
        String intent,
        double confidence,
        String resolutionSummary,
        String assignedQueue,
        Map<String, String> entities,
        Instant createdAt,
        long processingTimeMs
) {}
