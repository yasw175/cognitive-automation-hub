package com.ibmprep.cpa.service;

import com.ibmprep.cpa.cognitive.CognitiveClient;
import com.ibmprep.cpa.model.AssistResponse;
import com.ibmprep.cpa.model.ExecutionLog;
import com.ibmprep.cpa.model.IntentResult;
import com.ibmprep.cpa.model.ProcessDefinition;
import com.ibmprep.cpa.model.Ticket;
import com.ibmprep.cpa.repository.TicketRepository;
import com.ibmprep.cpa.workflow.ProcessRegistry;
import com.ibmprep.cpa.workflow.WorkflowEngine;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Business facade uniting workflow orchestration, User Assist, Agent Assist, and SLA metrics.
 */
public class AutomationService {

    private final CognitiveClient cognitiveClient;
    private final ProcessRegistry processRegistry;
    private final WorkflowEngine workflowEngine;
    private final TicketRepository repository;

    public AutomationService(CognitiveClient cognitiveClient,
                             ProcessRegistry processRegistry,
                             WorkflowEngine workflowEngine,
                             TicketRepository repository) {
        this.cognitiveClient = cognitiveClient;
        this.processRegistry = processRegistry;
        this.workflowEngine = workflowEngine;
        this.repository = repository;
    }

    public String activeProvider() {
        return cognitiveClient.providerName();
    }

    public Ticket submitTicket(String employeeId, String message, String priority) {
        String safeEmp = (employeeId == null || employeeId.isBlank()) ? "EMP000" : employeeId;
        String safePriority = (priority == null || priority.isBlank()) ? "MEDIUM" : priority.toUpperCase();
        return workflowEngine.processTicket(safeEmp, message, safePriority);
    }

    public AssistResponse userAssist(String message) {
        IntentResult result = cognitiveClient.classify(message);
        ProcessDefinition process = processRegistry.getForIntent(result.intent());
        boolean canAutoResolve = !"UNKNOWN".equals(result.intent())
                && result.confidence() >= process.autoResolveThreshold();

        String reply = canAutoResolve
                ? "I can help resolve your " + result.intent() + " request immediately. Follow the steps below."
                : "I am not fully certain about your request. Follow these quick checks or submit a ticket for "
                  + process.escalationQueue() + ".";

        return new AssistResponse(
                "USER_ASSIST",
                result.intent(),
                result.confidence(),
                canAutoResolve,
                reply,
                process.userAssistSteps(),
                canAutoResolve ? "SELF_SERVICE" : process.escalationQueue(),
                result.entities()
        );
    }

    public AssistResponse agentAssist(String message) {
        IntentResult result = cognitiveClient.classify(message);
        ProcessDefinition process = processRegistry.getForIntent(result.intent());
        boolean canAutoResolve = !"UNKNOWN".equals(result.intent())
                && result.confidence() >= process.autoResolveThreshold();
        String draft = cognitiveClient.draftAgentReply(message, result, process);

        return new AssistResponse(
                "AGENT_ASSIST",
                result.intent(),
                result.confidence(),
                canAutoResolve,
                draft,
                process.agentAssistChecklist(),
                process.escalationQueue(),
                result.entities()
        );
    }

    public List<Ticket> listTickets() {
        return repository.findAllTickets();
    }

    public List<ExecutionLog> listLogs() {
        return repository.findAllLogs();
    }

    public Collection<ProcessDefinition> listProcesses() {
        return processRegistry.allProcesses();
    }

    public Map<String, Object> computeMetrics() {
        List<Ticket> all = repository.findAllTickets();
        long total = all.size();
        long autoResolved = all.stream().filter(t -> "AUTO_RESOLVED".equals(t.status())).count();
        long escalated = total - autoResolved;

        double autoRate = total == 0 ? 0.0 : Math.round((autoResolved * 10000.0) / total) / 100.0;
        double avgLatency = total == 0 ? 0.0
                : Math.round(all.stream().mapToLong(Ticket::processingTimeMs).average().orElse(0.0) * 100.0) / 100.0;

        Map<String, Long> intentCounts = all.stream()
                .collect(Collectors.groupingBy(Ticket::intent, Collectors.counting()));

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("totalTickets", total);
        metrics.put("autoResolved", autoResolved);
        metrics.put("escalated", escalated);
        metrics.put("autoResolutionRatePct", autoRate);
        metrics.put("avgProcessingTimeMs", avgLatency);
        metrics.put("intentBreakdown", JsonUtil.mapToJson(intentCounts));
        return metrics;
    }
}
