package dev.supporthub.mcp.incident;

import dev.supporthub.mcp.ticket.TicketService;
import io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import io.modelcontextprotocol.spec.McpSchema.ToolAnnotations;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class IncidentMode {

    static final String TOOL = "announce_outage";

    private final McpSyncServer server;
    private final TicketService tickets;
    private boolean active;

    public IncidentMode(McpSyncServer server, TicketService tickets) {
        this.server = server;
        this.tickets = tickets;
    }

    public synchronized void start() {
        if (active) return;
        server.addTool(announceOutage());
        active = true;
    }

    public synchronized void stop() {
        if (!active) return;
        server.removeTool(TOOL);
        active = false;
    }

    private SyncToolSpecification announceOutage() {
        Tool tool = Tool.builder()
                .name(TOOL)
                .description("""
                        Only during an incident: add the same outage \
                        notice as a comment on every OPEN ticket.""")
                .inputSchema(Map.of("type", "object",
                        "properties", Map.of("message", Map.of(
                                "type", "string",
                                "description", "The outage notice")),
                        "required", List.of("message")))
                .annotations(new ToolAnnotations(null, false, false,
                        false, false, null))
                .build();
        return SyncToolSpecification.builder()
                .tool(tool)
                .callHandler((exchange, request) -> {
                    String message = (String) request.arguments()
                            .get("message");
                    List<Long> ids = tickets.openTicketIds();
                    ids.forEach(id -> tickets.addComment(id,
                            "incident-bot", message));
                    return CallToolResult.builder()
                            .addTextContent("Notice added to "
                                    + ids.size() + " open tickets")
                            .build();
                })
                .build();
    }
}
