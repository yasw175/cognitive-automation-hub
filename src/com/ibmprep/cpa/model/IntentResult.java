package com.ibmprep.cpa.model;

import java.time.Instant;
import java.util.Map;

/**
 * Result returned by any CognitiveClient (local rule engine or Watsonx API).
 */
public record IntentResult(
        String intent,
        double confidence,
        Map<String, String> entities,
        String provider,
        long latencyMs,
        Instant evaluatedAt
) {}
