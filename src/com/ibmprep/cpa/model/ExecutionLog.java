package com.ibmprep.cpa.model;

import java.time.Instant;

/**
 * Immutable audit trail record capturing every step inside the WorkflowEngine.
 */
public record ExecutionLog(
        String ticketId,
        String step,
        String status,
        String detail,
        long durationMs,
        Instant timestamp
) {}
