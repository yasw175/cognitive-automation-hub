package com.ibmprep.cpa.workflow;

import com.ibmprep.cpa.cognitive.CognitiveClient;
import com.ibmprep.cpa.model.ExecutionLog;
import com.ibmprep.cpa.model.IntentResult;
import com.ibmprep.cpa.model.ProcessDefinition;
import com.ibmprep.cpa.model.Ticket;
import com.ibmprep.cpa.repository.TicketRepository;

import java.time.Instant;
import java.util.UUID;

/**
 * Deterministic orchestration pipeline mirroring Watsonx Orchestrate:
 *   1. INGEST   -> Validate & assign tracking ID
 *   2. CLASSIFY -> Call CognitiveClient (intent + confidence + entities)
 *   3. DECIDE   -> Compare confidence against ProcessDefinition threshold
 *   4. ACT      -> Auto-resolve via ActionExecutor OR escalate to human queue
 *   5. AUDIT    -> Persist Ticket and step-by-step ExecutionLogs
 */
public class WorkflowEngine {

    private final CognitiveClient cognitiveClient;
    private final ProcessRegistry processRegistry;
    private final ActionExecutor actionExecutor;
    private final TicketRepository repository;

    public WorkflowEngine(CognitiveClient cognitiveClient,
                          ProcessRegistry processRegistry,
                          ActionExecutor actionExecutor,
                          TicketRepository repository) {
        this.cognitiveClient = cognitiveClient;
        this.processRegistry = processRegistry;
        this.actionExecutor = actionExecutor;
        this.repository = repository;
    }

    public Ticket processTicket(String employeeId, String message, String priority) {
        long pipelineStart = System.nanoTime();
        String ticketId = "TKT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        // Step 1: INGEST
        log(ticketId, "INGEST", "OK", "Received request from " + employeeId + " [priority=" + priority + "]", 1);

        // Step 2: CLASSIFY
        IntentResult intentResult = cognitiveClient.classify(message);
        log(ticketId, "CLASSIFY", "OK",
                "intent=" + intentResult.intent() + ", confidence=" + intentResult.confidence() +
                ", provider=" + intentResult.provider(),
                intentResult.latencyMs());

        // Step 3: DECIDE (policy lookup from externalized ProcessRegistry)
        ProcessDefinition process = processRegistry.getForIntent(intentResult.intent());
        boolean canAutoResolve = !"UNKNOWN".equals(intentResult.intent())
                && intentResult.confidence() >= process.autoResolveThreshold();
        String decisionDetail = String.format("threshold=%.2f, autoResolve=%s",
                process.autoResolveThreshold(), canAutoResolve);
        log(ticketId, "DECIDE", "OK", decisionDetail, 1);

        // Step 4: ACT or ESCALATE
        long actionStart = System.nanoTime();
        String status;
        String summary;
        String assignedQueue;

        if (canAutoResolve) {
            status = "AUTO_RESOLVED";
            summary = actionExecutor.execute(process.autoAction(), intentResult.entities());
            assignedQueue = "AUTOMATION_BOT";
            log(ticketId, "ACT", "AUTO_RESOLVED", "action=" + process.autoAction(), elapsedMs(actionStart));
        } else {
            status = "ESCALATED";
            assignedQueue = process.escalationQueue();
            summary = "Escalated to " + assignedQueue + " (confidence " + intentResult.confidence()
                    + " below threshold " + process.autoResolveThreshold() + "). SLA: " + process.slaMinutes() + " mins.";
            log(ticketId, "ESCALATE", "ESCALATED", "queue=" + assignedQueue, elapsedMs(actionStart));
        }

        // Step 5: AUDIT & PERSIST
        long totalMs = elapsedMs(pipelineStart);
        Ticket ticket = new Ticket(
                ticketId,
                employeeId,
                message,
                priority,
                status,
                intentResult.intent(),
                intentResult.confidence(),
                summary,
                assignedQueue,
                intentResult.entities(),
                Instant.now(),
                totalMs
        );
        repository.saveTicket(ticket);
        log(ticketId, "AUDIT", "SAVED", "Persisted ticket with total latency " + totalMs + "ms", 1);

        return ticket;
    }

    private void log(String ticketId, String step, String status, String detail, long durationMs) {
        repository.appendLog(new ExecutionLog(ticketId, step, status, detail, durationMs, Instant.now()));
    }

    private long elapsedMs(long startNano) {
        return Math.max(1L, (System.nanoTime() - startNano) / 1_000_000L);
    }
}
