package dev.supporthub.mcp.incident;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import dev.supporthub.mcp.ticket.TicketService;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.McpSchema.TextContent;
import io.modelcontextprotocol.modern.McpSchema.Tool;
import io.modelcontextprotocol.modern.McpSchema.ToolAnnotations;
import io.modelcontextprotocol.modern.server.McpSyncResponse;
import io.modelcontextprotocol.modern.server.feature.McpSyncTool;
import java.util.List;
import java.util.Map;
import org.springframework.ai.mcp.modern.InMemorySyncToolRepository;
import org.springframework.stereotype.Component;

@ConditionalOnProperty(name = "spring.ai.mcp.server.protocol",
        havingValue = "MODERN")
@Component
public class IncidentMode {

    static final String TOOL = "announce_outage";

    private final InMemorySyncToolRepository tools;
    private final TicketService tickets;
    private boolean active;

    public IncidentMode(InMemorySyncToolRepository tools,
            TicketService tickets) {
        this.tools = tools;
        this.tickets = tickets;
    }

    public synchronized void start() {
        if (active) return;
        tools.add(announceOutage());
        active = true;
    }

    public synchronized void stop() {
        if (!active) return;
        tools.remove(TOOL);
        active = false;
    }

    private McpSyncTool announceOutage() {
        Tool tool = Tool.builder(TOOL, Map.of("type", "object",
                        "properties", Map.of("message", Map.of(
                                "type", "string",
                                "description", "The outage notice")),
                        "required", List.of("message")))
                .description("""
                        Only during an incident: add the same outage \
                        notice as a comment on every OPEN ticket.""")
                .annotations(ToolAnnotations.builder()
                        .readOnlyHint(false).destructiveHint(false)
                        .idempotentHint(false).openWorldHint(false)
                        .build())
                .build();
        return McpSyncTool.of(tool, (ctx, request) -> {
            String message = (String) request.arguments().get("message");
            List<Long> ids = tickets.openTicketIds();
            ids.forEach(id -> tickets.addComment(id, "incident-bot",
                    message));
            return McpSyncResponse.result(CallToolResult.builder()
                    .addContent(TextContent.builder("Notice added to "
                            + ids.size() + " open tickets").build())
                    .isError(false)
                    .build());
        });
    }
}
