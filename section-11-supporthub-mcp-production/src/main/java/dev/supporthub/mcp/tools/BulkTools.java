package dev.supporthub.mcp.tools;

import org.springframework.security.access.prepost.PreAuthorize;
import dev.supporthub.mcp.ticket.TicketService;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import io.modelcontextprotocol.modern.server.McpSyncNotifier;
import org.springframework.stereotype.Component;

@Component
public class BulkTools {

    private final TicketService tickets;

    public BulkTools(TicketService tickets) {
        this.tickets = tickets;
    }

    public record BulkResult(String from, String to, int moved) { }

    @PreAuthorize("hasAuthority('SCOPE_tickets.write')")
    @McpTool(name = "bulk_reassign",
            description = """
                    Move every ticket that is not CLOSED from one \
                    agent to another, e.g. when an agent goes on \
                    holiday. Reports progress while it works.""",
            annotations = @McpAnnotations(readOnlyHint = false,
                    destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public BulkResult bulkReassign(
            McpSyncNotifier notifier,
            @McpToolParam(description = "Current agent username")
            String from,
            @McpToolParam(description = "New agent username")
            String to) {
        List<Long> ids = tickets.activeTicketIds(from);
        int done = 0;
        for (long id : ids) {
            tickets.assign(id, to);
            done++;
            notifier.progress(done, (double) ids.size(),
                    "Moved ticket " + id);
        }
        return new BulkResult(from, to, done);
    }
}
