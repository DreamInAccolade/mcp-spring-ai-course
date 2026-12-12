# MCP Server Development with Java, Spring Boot & Spring AI

Course code for the Udemy course. You build **SupportHub MCP**, a help desk MCP server (tickets, customers, knowledge base), step by step.

## Versions
- Java 25 (Java 21 is the minimum: `section-03-hello-mcp` targets 25 like the video, the other projects target 21), Maven wrapper included in every project
- Spring Boot 4.2.0, Spring AI 2.1.0 (MCP Java SDK 2.2.0)
- MCP transport: Streamable HTTP (`spring.ai.mcp.server.protocol=STREAMABLE`); the stateless MODERN protocol comes later in the course
- Docker (PostgreSQL 18 via Docker Compose and Testcontainers)
- Node.js 22.19+ for MCP Inspector

## Folders
| Folder | Lectures | What it is |
|---|---|---|
| `section-03-hello-mcp/` | 3.1-3.7 | First MCP server: greeting + time tools, STDIO profile |
| `section-04-supporthub-mcp/` | 4.1-4.7 | SupportHub backend: Spring Boot 4.2, PostgreSQL, Flyway, Testcontainers |
| `section-05-async-mcp/` | 5.10 | Async tools with WebFlux and `Mono` |
| `supporthub-mcp/` | 5.1-6.8 | SupportHub MCP server: tools, structured output, progress, resources, prompts, completions, dynamic tools (Streamable HTTP) |
| `section-07-supporthub-mcp-modern/` | 7.2-7.5 | SupportHub on the 2026-07-28 MODERN protocol: close_ticket / reopen_ticket with multi round-trip requests, requestState, capabilities |
| `section-07-legacy-elicitation/` | 7.6 | Elicitation the 2025-11-25 way (Streamable HTTP + McpSyncRequestContext) |
| `section-08-support-copilot/` | 8.1-8.10 | Support Copilot: a Spring AI agent (Claude) that uses SupportHub over the MODERN protocol: chat API with memory, tool confirmations, call limits, form answers, streaming chat page, standup lab |

## Run SupportHub
```bash
cd supporthub-mcp
./mvnw spring-boot:run        # Docker Compose starts PostgreSQL automatically
# MCP endpoint: http://localhost:8080/mcp
npx @modelcontextprotocol/inspector
```

## Run the tests
```bash
cd supporthub-mcp
./mvnw test                   # needs Docker running (Testcontainers)
```

Each section folder is a complete, runnable Maven project.

## Run Support Copilot (Section 8)
```bash
cd section-07-supporthub-mcp-modern && ./mvnw spring-boot:run   # SupportHub on :8080
# new terminal
export ANTHROPIC_API_KEY=...        # PowerShell: $env:ANTHROPIC_API_KEY="..."
cd section-08-support-copilot && ./mvnw spring-boot:run          # http://localhost:8081
```
Never commit your API key. `CopilotLiveTest` calls the real Claude API and runs only when `ANTHROPIC_API_KEY` is set.

Note: MCP Inspector does not speak the MODERN protocol yet, so the Section 7 server is tested with the modern Java client (`./mvnw test`).

## Run the secured stack (Section 9)
Three projects: an authorization server (:9000), SupportHub as an OAuth resource server (:8080) and the Copilot (:8081).
```bash
# 1. authorization server
export COPILOT_CLIENT_SECRET=choose-a-local-secret READONLY_CLIENT_SECRET=choose-another
cd section-09-supporthub-auth && ./mvnw spring-boot:run

# 2. SupportHub, OAuth profile (new terminal; needs Docker for Postgres)
export MCP_STATE_SECRET=at-least-32-characters-of-random-text
cd section-09-supporthub-mcp-secure && ./mvnw spring-boot:run -Dspring-boot.run.profiles=oauth

# 3. Copilot, OAuth profile (new terminal)
export ANTHROPIC_API_KEY=... COPILOT_CLIENT_SECRET=choose-a-local-secret
cd section-09-support-copilot-secure && ./mvnw spring-boot:run -Dspring-boot.run.profiles=oauth
```
SupportHub profiles: none = open (local only), `apikey` (set `SUPPORTHUB_API_KEY_ID` and `SUPPORTHUB_API_KEY_SECRET`; the Copilot's `apikey` profile reads `SUPPORTHUB_API_KEY` as `id.secret`), `oauth`.
Secrets have no default on purpose: the application does not start without them. Never commit them.
Every tool call writes one `AUDIT` log line: tool, caller, outcome, milliseconds.

## Tests and CI (Section 10)
```bash
cd section-10-supporthub-mcp-tested
./mvnw test                               # unit, integration, security and contract tests (Docker needed)
./mvnw test -Dcontract.update=true        # accept a change of the tool contract (src/test/resources/contract/tools.json)
```
Evals (real Claude calls, SupportHub must run on :8080 without a security profile):
```bash
cd section-10-support-copilot-evals && ./mvnw test -Dtest=ToolChoiceEvalTest
```
`.github/workflows/ci.yml` runs the server tests on every push; `evals.yml` runs the evals on demand and nightly, and needs the repository secret `ANTHROPIC_API_KEY`.

## Production and deployment (Section 11)
Folder `section-11-supporthub-mcp-production`: the Section 10 server plus metrics, tracing, limits, image builds and Kubernetes files.
```bash
cd section-11-supporthub-mcp-production
./mvnw test                                  # 49 tests (Docker needed)

# JVM container image (no Dockerfile)
./mvnw spring-boot:build-image -DskipTests -Dspring-boot.build-image.imageName=supporthub-mcp:0.1.0

# GraalVM native image; Spring profiles are fixed at build time
./mvnw -Pnative spring-boot:build-image -DskipTests -Daot.profiles=apikey \
  -Dspring-boot.build-image.imageName=supporthub-mcp:0.1.0-native

# Kubernetes (edit the image name; create the namespace and the real Secret first)
kubectl apply -f k8s/
```
- Metrics and health are on the management port 9090 (`/actuator/prometheus`, `/actuator/health/liveness`, `/actuator/health/readiness`). Each tool call is timed as `mcp.tool.call` with the tags `tool` and `outcome`.
- Tracing: OTLP to `OTLP_TRACES_URL` (default `http://localhost:4318/v1/traces`), sampling `TRACE_SAMPLING` (default 0.1). `MetaTraceparentFilter` copies `params._meta.traceparent` to the `traceparent` header. Local Jaeger: `docker run --rm -p 16686:16686 -p 4318:4318 jaegertracing/jaeger`.
- Limits: `spring.ai.mcp.server.modern.max-request-size` (1MB here), `SUPPORTHUB_RATE_LIMIT` calls per caller per minute (default 120, in memory, one counter per instance).
- Several instances must share `MCP_STATE_SECRET`.
- `k8s/examples/secret.yaml` is an example only and is not applied with the folder. `registry/server.json` is a sample entry for the MCP Registry (lecture 11.9); SupportHub itself is an internal server and is not published.

## Migration and legacy clients (Section 12)
Four small folders, one per lecture.

| Folder | Lecture | What it is |
| --- | --- | --- |
| `section-12-inventory-mcp-1x` | 12.1 | A small MCP server on Spring Boot 3.5 and Spring AI 1.1 (the "before") |
| `section-12-inventory-mcp-2x` | 12.1 | The same server moved to Spring Boot 4.2 and Spring AI 2.1 (the "after") |
| `section-12-supporthub-mcp-dual` | 12.2, 12.3 | SupportHub from Section 11, able to start for modern clients or for older Streamable HTTP clients |
| `section-12-shipping-mcp` | 12.4 | An MCP server that wraps an existing REST API with `RestClient` |

```bash
# 12.1: run the old and the new version (both on port 8090, one at a time)
cd section-12-inventory-mcp-1x && ./mvnw spring-boot:run
cd section-12-inventory-mcp-2x && ./mvnw spring-boot:run

# 12.2 / 12.3: one jar, two instances, one protocol each
cd section-12-supporthub-mcp-dual
./mvnw test                                   # 52 tests (Docker needed)
./mvnw -DskipTests package
java -jar target/*.jar                        # modern clients, port 8080
SPRING_AI_MCP_SERVER_PROTOCOL=STREAMABLE SERVER_PORT=8082 MANAGEMENT_SERVER_PORT=9092 \
  java -jar target/*.jar                      # older clients, port 8082

# 12.4: REST wrapper with a built-in stub of the shipping API
cd section-12-shipping-mcp
./mvnw test                                   # 3 tests, no Docker
./mvnw spring-boot:run -Dspring-boot.run.profiles=stub   # port 8095
```
- What breaks when you move from Spring AI 1.x to 2.x in this sample: the MCP annotation package (`org.springaicommunity.mcp.annotation` becomes `org.springframework.ai.mcp.annotation`), Jackson 2 becomes Jackson 3 (`tools.jackson`), and a checked exception thrown by a tool turns into a protocol error, so the 2.x version uses an unchecked exception.
- One instance speaks one protocol. The classes that need the modern protocol carry `@ConditionalOnProperty(name = "spring.ai.mcp.server.protocol", havingValue = "MODERN")`; `LegacyCloseTicketTools` is the Streamable HTTP version of the close confirmation.
- The legacy instance has no `reopen_ticket` and no incident mode tools.

## Capstone: an SLA module (Section 13)
Folder `section-13-supporthub-mcp-capstone`: the Section 11 server plus the capstone solution. Try the challenge from lecture 13.1 on your own copy of Section 11 first, then compare.
```bash
cd section-13-supporthub-mcp-capstone
./mvnw test          # 71 tests (Docker needed)
```
The challenge (lecture 13.1): add an SLA module to SupportHub.
- Policy, hours to resolve a ticket, counted from its creation:

  | Plan | URGENT | HIGH | MEDIUM | LOW |
  | --- | --- | --- | --- | --- |
  | ENTERPRISE | 2 | 8 | 24 | 72 |
  | PRO | 4 | 24 | 48 | 120 |
  | FREE | 24 | 72 | 120 | 240 |

- A ticket is AT_RISK when less than a quarter of its time is left, BREACHED when the deadline has passed, MET when it was resolved or closed in time, ON_TRACK otherwise.
- Offer: `get_sla_status`, `list_sla_at_risk`, `extend_sla` (with a reason, recording who granted it) and the resource `sla://policy`.
- Done means: reading needs `tickets.read`, extending needs a new scope `sla.write`; the rules are tested without a database; the tools are tested through an MCP client; the tool contract snapshot is updated.

What the solution adds:
- `V3__sla.sql`: the tables `sla_policy` (hours to resolve, by plan and priority) and `sla_extension` (extra time, with reason and who granted it). It also makes seed tickets 1 and 4 a few hours old, so a fresh database has one ticket at risk and one breached.
- Package `sla`: `SlaCalculator` (the rules, no database, no clock), `SlaService`, `SlaStatus`.
- Tools `get_sla_status` and `list_sla_at_risk` (scope `tickets.read`) and `extend_sla` (new scope `sla.write`).
- Resource `sla://policy`: the policy table in Markdown.
- Tests: `SlaCalculatorTest` (plain JUnit), `SlaServiceTest` (real database, fixed clock), `SlaToolsTest` (MCP client), `SlaSecurityTest` (scopes), and the tool contract snapshot with the three new tools.
- With the `oauth` profile, the client needs the new scope. In `section-09-supporthub-auth`, add `- sla.write` under the scopes of the `support-copilot` client.
