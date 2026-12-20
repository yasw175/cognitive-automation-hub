# Cognitive Process Automation Hub (Pure Java 17)

A **zero-dependency, Java-focused portfolio project** tailored to **IBM Consulting — Associate System Engineer (Job ID: 149979, Cognitive Process Automation)**.

It runs out of the box with **OpenJDK 17+** (no Maven, Gradle, or paid IBM Cloud account required) and implements the core engineering patterns behind **Watsonx Orchestrate**, **Watsonx Assistant**, **Agent Assist / User Assist**, and **IDCP / IBM Consulting Advantage** reusable assets.

## Quick Start

### 1. Run the Offline End-to-End Demo (fastest way to study)
```bash
chmod +x run.sh
./run.sh --demo
```
(On Windows: `run.bat --demo`)

### 2. Start the Live REST API Server (port 8080)
```bash
./run.sh
```

### 3. Test the REST API with `curl`
```bash
# Health check
curl http://localhost:8080/health

# View externalized IDCP-style process definitions
curl http://localhost:8080/api/processes

# Submit a ticket through the full Cognitive Process Automation workflow
curl -X POST http://localhost:8080/api/tickets \
  -H "Content-Type: application/json" \
  -d '{"employeeId":"EMP1042","message":"Urgent: forgot my password and MFA login locked ERR-401","priority":"HIGH"}'

# User Assist (self-service guidance)
curl -X POST http://localhost:8080/api/user-assist \
  -H "Content-Type: application/json" \
  -d '{"message":"VPN gateway certificate error for EMP2091"}'

# Agent Assist (human-in-the-loop co-pilot)
curl -X POST http://localhost:8080/api/agent-assist \
  -H "Content-Type: application/json" \
  -d '{"message":"My salary payslip looks wrong for EMP5001"}'

# Metrics & audit trail
curl http://localhost:8080/api/metrics
curl http://localhost:8080/api/logs
```

## Optional: Connect a Real Watsonx Endpoint
Set environment variables before running `./run.sh`:
```bash
export WATSONX_ENDPOINT_URL="https://<region>.ml.cloud.ibm.com/..."
export WATSONX_API_KEY="<your-ibm-cloud-key>"
./run.sh
```
When unset or unreachable, `WatsonxHttpClient` automatically degrades to `LocalCognitiveClient` so SLAs aren't broken.

## Project Architecture & JD Mapping

| File / Package | Core Java Concepts Used | IBM JD Concept It Mirrors |
| --- | --- | --- |
| `config/process-definitions.properties` | Externalized key-value config | **IDCP / IBM Consulting Advantage** reusable assets |
| `model/*.java` | Java 17 `record`s, immutability | Clean domain DTOs |
| `cognitive/CognitiveClient.java` | Interface, Strategy Pattern | Provider abstraction over **Watson APIs / Watsonx** |
| `cognitive/LocalCognitiveClient.java` | Regex entity extraction, weighted scoring, switch expressions | Offline intent classifier (like **Watsonx Assistant**) |
| `cognitive/WatsonxHttpClient.java` | `java.net.http.HttpClient`, graceful fallback | Real **Watsonx REST API** integration blueprint |
| `workflow/ProcessRegistry.java` | Java Streams, `Collectors`, NIO `Path` | Loading declarative process definitions |
| `workflow/WorkflowEngine.java` | 5-step pipeline orchestration (`INGEST → CLASSIFY → DECIDE → ACT/ESCALATE → AUDIT`) | **Watsonx Orchestrate** automation flow |
| `workflow/ActionExecutor.java` | Switch expressions | Downstream RPA bot / ITSM execution |
| `repository/TicketRepository.java` | `ConcurrentHashMap`, `CopyOnWriteArrayList`, `Optional` | Thread-safe audit & ticket persistence |
| `service/AutomationService.java` | Facade, Streams (`groupingBy`, `averagingLong`) | **User Assist**, **Agent Assist**, SLA metrics |
| `api/ApiServer.java` | Built-in `com.sun.net.httpserver.HttpServer`, `Executors` | REST API layer (maps 1:1 to Spring Boot `@RestController`) |

## 1-Day Study Plan (6–8 Hours)

1. **Hour 1 — Run & Trace:** Run `./run.sh --demo`, inspect console output, and trace one ticket through `Main.java` → `WorkflowEngine.java`.
2. **Hours 2–3 — Domain & Strategy Pattern:** Read `model/*.java` and `cognitive/*.java`. Practice explaining *why* `CognitiveClient` is an interface (swapping local rules ↔ Watsonx without changing business logic).
3. **Hours 4–5 — Workflow & Config-Driven Automation:** Read `config/process-definitions.properties`, `ProcessRegistry.java`, and `WorkflowEngine.java`. Add one new intent (e.g. `EMAIL_OUTLOOK`) purely in config + keywords and re-run.
4. **Hour 6 — REST Layer & Concurrency:** Study `ApiServer.java` and `TicketRepository.java`. Note why `ConcurrentHashMap` and `CopyOnWriteArrayList` are used with the 8-thread executor pool.
5. **Hour 7 — Metrics & Streams:** Study `computeMetrics()` in `AutomationService.java` and be ready to explain how auto-resolution rate and latency help Automation Project Managers and RPA Architects.
6. **Hour 8 — Interview Pitch Practice:** Rehearse a 60-second walkthrough of the project highlighting **process definition decoupling, confidence-threshold escalation, User/Agent Assist, and fault-tolerant API fallback**.
