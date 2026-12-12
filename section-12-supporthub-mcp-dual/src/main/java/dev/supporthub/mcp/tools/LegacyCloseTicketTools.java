package dev.supporthub.mcp.tools;

import dev.supporthub.mcp.ticket.Status;
import dev.supporthub.mcp.ticket.TicketDetails;
import dev.supporthub.mcp.ticket.TicketService;
import io.modelcontextprotocol.spec.McpSchema.ElicitResult.Action;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.mcp.annotation.context.McpSyncRequestContext;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

/**
 * close_ticket for clients that still speak the 2025 protocol
 * (lecture 12.2). Same name, same service, another conversation:
 * the server asks the client on the open session and waits.
 */
@ConditionalOnProperty(name = "spring.ai.mcp.server.protocol",
        havingValue = "STREAMABLE")
@Component
public class LegacyCloseTicketTools {

    public record CloseConfirmation(boolean confirm, String note) { }

    private final TicketService tickets;

    public LegacyCloseTicketTools(TicketService tickets) {
        this.tickets = tickets;
    }

    @PreAuthorize("hasAuthority('SCOPE_tickets.write')")
    @McpTool(name = "close_ticket",
            description = """
                    Close a ticket. The user is asked to confirm \
                    before anything changes.""",
            annotations = @McpAnnotations(readOnlyHint = false,
                    destructiveHint = true, idempotentHint = true,
                    openWorldHint = false))
    public String closeTicket(McpSyncRequestContext ctx,
            @McpToolParam(description = "Ticket id, e.g. 4")
            long ticketId) {
        TicketDetails ticket = tickets.get(ticketId);
        if (ticket.status() == Status.CLOSED) {
            return "Ticket #" + ticketId + " is already closed.";
        }
        if (!ctx.elicitEnabled()) {
            return "This client can't ask the user. Ticket #"
                    + ticketId + " stays open.";
        }
        var answer = ctx.elicit(e -> e.message("Close ticket #"
                + ticketId + " \"" + ticket.subject() + "\"?"),
                CloseConfirmation.class);
        if (answer.action() != Action.ACCEPT
                || !answer.structuredContent().confirm()) {
            return "Ticket #" + ticketId + " stays open.";
        }
        String note = answer.structuredContent().note();
        if (note != null && !note.isBlank()) {
            tickets.addComment(ticketId, "support-copilot", note);
        }
        tickets.close(ticketId);
        return "Ticket #" + ticketId + " closed.";
    }
}
