package com.ibmprep.cpa.cognitive;

import com.ibmprep.cpa.model.IntentResult;
import com.ibmprep.cpa.model.ProcessDefinition;

/**
 * Strategy interface decoupling cognitive NLP/AI providers from workflow orchestration.
 * Swap LocalCognitiveClient for WatsonxHttpClient without modifying WorkflowEngine.
 */
public interface CognitiveClient {

    String providerName();

    IntentResult classify(String message);

    String draftAgentReply(String message, IntentResult result, ProcessDefinition process);
}
