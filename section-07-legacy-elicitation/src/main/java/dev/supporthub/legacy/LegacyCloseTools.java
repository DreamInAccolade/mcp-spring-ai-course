package dev.supporthub.legacy;

import io.modelcontextprotocol.spec.McpSchema.ElicitResult.Action;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.mcp.annotation.context.McpSyncRequestContext;
import org.springframework.stereotype.Component;

@Component
public class LegacyCloseTools {

    // A tiny in-memory stand-in for SupportHub's tickets
    final Map<Long, String> status = new ConcurrentHashMap<>(
            Map.of(4L, "OPEN", 5L, "OPEN"));

    public record CloseConfirmation(boolean confirm, String note) { }

    @McpTool(name = "close_ticket",
            description = "Close a ticket after the user confirms.")
    public String closeTicket(McpSyncRequestContext ctx,
            @McpToolParam(description = "Ticket id") long ticketId) {
        if (!ctx.elicitEnabled()) {
            return "This client can't ask the user. Ticket #"
                    + ticketId + " stays open.";
        }
        // Blocks until the user answers: the server sends
        // elicitation/create on the open request stream
        var answer = ctx.elicit(e -> e.message(
                "Close ticket #" + ticketId + "?"),
                CloseConfirmation.class);
        if (answer.action() != Action.ACCEPT
                || !answer.structuredContent().confirm()) {
            return "Ticket #" + ticketId + " stays open.";
        }
        status.put(ticketId, "CLOSED");
        return "Ticket #" + ticketId + " closed.";
    }
}
