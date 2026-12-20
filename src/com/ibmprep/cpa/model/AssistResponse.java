package com.ibmprep.cpa.model;

import java.util.List;
import java.util.Map;

/**
 * Response payload for both User Assist (self-service) and Agent Assist (human co-pilot).
 */
public record AssistResponse(
        String mode,              // USER_ASSIST | AGENT_ASSIST
        String intent,
        double confidence,
        boolean autoResolveRecommended,
        String suggestedReply,
        List<String> stepsOrChecklist,
        String routingQueue,
        Map<String, String> extractedEntities
) {}
