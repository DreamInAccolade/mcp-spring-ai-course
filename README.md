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
