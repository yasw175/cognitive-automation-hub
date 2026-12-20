package com.ibmprep.cpa.model;

import java.util.List;

/**
 * Represents a declarative business process definition loaded from external config.
 * Mirrors how IBM Consulting Advantage / IDCP separates reusable process assets from code.
 */
public record ProcessDefinition(
        String intent,
        double autoResolveThreshold,
        String autoAction,
        String escalationQueue,
        int slaMinutes,
        List<String> userAssistSteps,
        List<String> agentAssistChecklist
) {}
