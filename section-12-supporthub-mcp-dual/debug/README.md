# Debugging helpers (lecture 10.5)

Start the server with wire traces: `./mvnw spring-boot:run -Dspring-boot.run.profiles=debug`

Send one modern request by hand (from this folder):
```bash
curl -s -X POST http://localhost:8080/mcp \
  -H 'Content-Type: application/json' \
  -H 'Accept: application/json, text/event-stream' \
  -H 'MCP-Protocol-Version: 2026-07-28' \
  -H 'Mcp-Method: tools/call' \
  -H 'Mcp-Name: get_ticket' \
  -d @get-ticket.json
```
Debug logs contain full arguments. Use them on your machine only.
