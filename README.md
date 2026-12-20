# Cognitive Process Automation Hub

A zero-dependency **Java 17** REST service for automated IT/HR ticket triage, confidence-based workflow orchestration, self-service guidance, and human-in-the-loop agent assistance.

## Key Features

- **Declarative Workflow Engine:** Runs requests through a 5-stage pipeline (`INGEST → CLASSIFY → DECIDE → ACT / ESCALATE → AUDIT`) using thresholds and routing rules loaded from external configuration (`config/process-definitions.properties`).
- **Pluggable Cognitive Providers:** Uses the Strategy pattern (`CognitiveClient`) to decouple classification logic from orchestration. Includes an offline rule/regex engine (`LocalCognitiveClient`) and a REST client blueprint (`WatsonxHttpClient`) with automatic fallback on network or credential failure.
- **User Assist & Agent Assist APIs:** Exposes dedicated endpoints for end-user self-service steps and agent co-pilot replies, checklists, and escalation routing.
- **Audit Trail & SLA Metrics:** Records immutable per-step execution logs in a thread-safe store (`ConcurrentHashMap`, `CopyOnWriteArrayList`) and aggregates auto-resolution rate, escalation counts, and processing latency via Java Streams.

## Project Structure

```text
cognitive-automation-hub/
├── config/
│   └── process-definitions.properties   # Externalized thresholds, actions, queues, SLAs
├── run.sh                               # Linux/macOS compile & run script
├── run.bat                              # Windows compile & run script
└── src/com/ibmprep/cpa/
    ├── Main.java                        # Entry point (--demo or HTTP server mode)
    ├── api/ApiServer.java               # Built-in JDK HttpServer REST endpoints
    ├── cognitive/
    │   ├── CognitiveClient.java         # Provider interface (Strategy pattern)
    │   ├── LocalCognitiveClient.java    # Offline intent classifier & entity extractor
    │   └── WatsonxHttpClient.java       # HTTP client adapter with graceful fallback
    ├── model/                           # Immutable Java 17 domain records
    ├── repository/TicketRepository.java # Thread-safe in-memory storage & audit logs
    ├── service/
    │   ├── AutomationService.java       # Facade for assist modes & SLA metrics
    │   └── JsonUtil.java                # Zero-dependency JSON serializer/parser
    └── workflow/
        ├── ActionExecutor.java          # Simulated downstream action runner
        ├── ProcessRegistry.java         # Config loader & lookup registry
        └── WorkflowEngine.java          # Core orchestration pipeline
```

## Prerequisites

- **OpenJDK 17+** (no Maven, Gradle, or external libraries required)

## Quick Start

### Run the Offline Demo

```bash
chmod +x run.sh
./run.sh --demo
```

(On Windows: `run.bat --demo`)

### Start the REST API Server

```bash
./run.sh
```

The server listens on `http://localhost:8080` (configurable via the `PORT` environment variable).

## API Endpoints

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/health` | Service status and active cognitive provider |
| `GET` | `/api/processes` | List loaded process definitions and thresholds |
| `POST` | `/api/tickets` | Submit a ticket through the automated triage pipeline |
| `GET` | `/api/tickets` | List all processed tickets |
| `POST` | `/api/user-assist` | Return self-service troubleshooting steps for end users |
| `POST` | `/api/agent-assist` | Return suggested reply, checklist, and routing queue for agents |
| `GET` | `/api/metrics` | Auto-resolution rate, escalation counts, average latency, and intent breakdown |
| `GET` | `/api/logs` | Immutable step-by-step workflow audit trail |

### Example Requests

```bash
# Submit a ticket
curl -s -X POST http://localhost:8080/api/tickets \
  -H "Content-Type: application/json" \
  -d '{"employeeId":"EMP1042","message":"Urgent: forgot my password and MFA login locked ERR-401","priority":"HIGH"}' | python3 -m json.tool

# User Assist
curl -s -X POST http://localhost:8080/api/user-assist \
  -H "Content-Type: application/json" \
  -d '{"message":"VPN gateway certificate error for EMP2091"}' | python3 -m json.tool

# Agent Assist
curl -s -X POST http://localhost:8080/api/agent-assist \
  -H "Content-Type: application/json" \
  -d '{"message":"My salary payslip looks wrong for EMP5001"}' | python3 -m json.tool

# Metrics & audit logs
curl -s http://localhost:8080/api/metrics | python3 -m json.tool
curl -s http://localhost:8080/api/logs | python3 -m json.tool
```

## Optional External Provider Configuration

To route classification calls to an external REST endpoint instead of the local engine, set these environment variables before starting the server:

```bash
export WATSONX_ENDPOINT_URL="https://<endpoint-url>"
export WATSONX_API_KEY="<api-key>"
./run.sh
```

If unset or unreachable, the client automatically falls back to `LocalCognitiveClient`.

## Extending with a New Workflow

1. Add intent rules (`<INTENT>.threshold`, `autoAction`, `escalationQueue`, `slaMinutes`, `userSteps`, `agentChecklist`) to `config/process-definitions.properties`.
2. Add matching keywords in `LocalCognitiveClient.java`.
3. Add the corresponding execution handler in `ActionExecutor.java`.
