package com.ibmprep.cpa;

import com.ibmprep.cpa.api.ApiServer;
import com.ibmprep.cpa.cognitive.CognitiveClient;
import com.ibmprep.cpa.cognitive.LocalCognitiveClient;
import com.ibmprep.cpa.cognitive.WatsonxHttpClient;
import com.ibmprep.cpa.model.AssistResponse;
import com.ibmprep.cpa.model.Ticket;
import com.ibmprep.cpa.repository.TicketRepository;
import com.ibmprep.cpa.service.AutomationService;
import com.ibmprep.cpa.workflow.ActionExecutor;
import com.ibmprep.cpa.workflow.ProcessRegistry;
import com.ibmprep.cpa.workflow.WorkflowEngine;

import java.nio.file.Path;
import java.util.Arrays;

/**
 * Entry point for Cognitive Automation Hub.
 * Run with:
 *   --demo   Runs an offline end-to-end simulation and exits (great for quick study!)
 *   (default) Starts the live REST API server on port 8080 (or PORT env var).
 */
public class Main {

    public static void main(String[] args) throws Exception {
        Path configPath = Path.of("config", "process-definitions.properties");
        ProcessRegistry registry = new ProcessRegistry(configPath);

        // Dependency Injection wiring (same pattern Spring Boot automates with @Bean)
        CognitiveClient localClient = new LocalCognitiveClient();
        String watsonxUrl = System.getenv("WATSONX_ENDPOINT_URL");
        String watsonxKey = System.getenv("WATSONX_API_KEY");
        CognitiveClient cognitiveClient = new WatsonxHttpClient(watsonxUrl, watsonxKey, localClient);

        ActionExecutor actionExecutor = new ActionExecutor();
        TicketRepository repository = new TicketRepository();
        WorkflowEngine engine = new WorkflowEngine(cognitiveClient, registry, actionExecutor, repository);
        AutomationService service = new AutomationService(cognitiveClient, registry, engine, repository);

        boolean demoMode = Arrays.asList(args).contains("--demo");
        if (demoMode) {
            runDemo(service);
            return;
        }

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        new ApiServer(service, port).start();
    }

    private static void runDemo(AutomationService service) {
        System.out.println("=== Cognitive Process Automation Hub: Demo Run ===");
        System.out.println("Provider: " + service.activeProvider() + "\n");

        Ticket t1 = service.submitTicket("EMP1042",
                "Urgent: I forgot my password and my MFA login is locked out ERR-401", "HIGH");
        Ticket t2 = service.submitTicket("EMP2091",
                "VPN tunnel gateway keeps failing certificate check after update", "HIGH");
        Ticket t3 = service.submitTicket("EMP3300",
                "Can someone check the cafeteria menu for tomorrow?", "LOW");
        Ticket t4 = service.submitTicket("EMP4120",
                "Need to install IntelliJ software license on my new laptop", "MEDIUM");

        for (Ticket t : service.listTickets()) {
            System.out.printf("[%s] %-14s | %-15s | conf=%.2f | %s%n",
                    t.id(), t.status(), t.intent(), t.confidence(), t.resolutionSummary());
        }

        System.out.println("\n--- Sample User Assist Output ---");
        AssistResponse ua = service.userAssist("Forgot password and OTP not working for EMP1042");
        System.out.println("Intent: " + ua.intent() + " | Auto-Resolve: " + ua.autoResolveRecommended());
        System.out.println("Steps: " + ua.stepsOrChecklist());

        System.out.println("\n--- Sample Agent Assist Output ---");
        AssistResponse aa = service.agentAssist("My salary payslip is wrong for EMP5001");
        System.out.println("Suggested Reply: " + aa.suggestedReply());
        System.out.println("Checklist: " + aa.stepsOrChecklist());

        System.out.println("\n--- SLA & Automation Metrics ---");
        System.out.println(service.computeMetrics());
        System.out.println("Total audit log entries recorded: " + service.listLogs().size());
    }
}
