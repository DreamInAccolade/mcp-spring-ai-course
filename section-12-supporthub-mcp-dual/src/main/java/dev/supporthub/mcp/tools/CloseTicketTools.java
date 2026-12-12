package dev.supporthub.mcp.tools;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import dev.supporthub.mcp.ticket.Status;
import dev.supporthub.mcp.ticket.TicketDetails;
import dev.supporthub.mcp.ticket.TicketService;
import io.modelcontextprotocol.modern.McpSchema.CallToolOutcome;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.McpSchema.ElicitFormRequest;
import io.modelcontextprotocol.modern.McpSchema.ElicitResult;
import io.modelcontextprotocol.modern.McpSchema.InputRequiredResult;
import io.modelcontextprotocol.modern.McpSchema.TextContent;
import java.util.List;
import java.util.Map;
import org.springframework.ai.mcp.annotation.McpClientCapability;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.ai.mcp.annotation.context.McpModernRequestContext;
import org.springframework.stereotype.Component;

@ConditionalOnProperty(name = "spring.ai.mcp.server.protocol",
        havingValue = "MODERN")
@Component
public class CloseTicketTools {

    private final TicketService tickets;

    public CloseTicketTools(TicketService tickets) {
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
    public CallToolOutcome closeTicket(McpModernRequestContext ctx,
            @McpToolParam(description = "Ticket id, e.g. 4")
            long ticketId,
            @McpToolParam(required = false, description = """
                    Only for clients that cannot show a form: \
                    true once the user confirmed in the chat""")
            Boolean confirmed) {

        TicketDetails ticket = tickets.get(ticketId);
        if (ticket.status() == Status.CLOSED) {
            return text("Ticket #" + ticketId + " is already closed.");
        }
        String stamp = tickets.versionStamp(ticketId);

        // Graceful fallback: no form support on this client
        if (!ctx.clientCapabilities().supportsElicitationForm()) {
            if (!Boolean.TRUE.equals(confirmed)) {
                return text("Ask the user to confirm closing ticket #"
                        + ticketId + ", then call again with confirmed=true.");
            }
            return close(ticketId, null);
        }

        // First round, or the ticket changed while the user decided
        ElicitResult answer = ctx.inputResponse("confirm",
                ElicitResult.class);
        if (answer == null || !stamp.equals(ctx.requestState())) {
            return askToConfirm(ticket, stamp);
        }
        if (answer.action() != ElicitResult.Action.ACCEPT
                || !Boolean.TRUE.equals(answer.content().get("confirm"))) {
            return text("Ticket #" + ticketId + " stays open.");
        }
        return close(ticketId, (String) answer.content().get("note"));
    }

    @PreAuthorize("hasAuthority('SCOPE_tickets.write')")
    @McpTool(name = "reopen_ticket",
            description = "Reopen a closed ticket. Asks the user why.",
            requiredCapabilities = McpClientCapability.ELICITATION_FORM,
            annotations = @McpAnnotations(readOnlyHint = false,
                    destructiveHint = false, idempotentHint = false,
                    openWorldHint = false))
    public CallToolOutcome reopenTicket(McpModernRequestContext ctx,
            @McpToolParam(description = "Ticket id") long ticketId) {
        ElicitResult answer = ctx.inputResponse("reason",
                ElicitResult.class);
        if (answer == null) {
            return InputRequiredResult.builder()
                    .elicit("reason", ElicitFormRequest.builder(
                            "Why reopen ticket #" + ticketId + "?",
                            Map.of("type", "object",
                                    "properties", Map.of("reason", Map.of(
                                            "type", "string",
                                            "title", "Reason")),
                                    "required", List.of("reason")))
                            .build())
                    .build();
        }
        if (answer.action() != ElicitResult.Action.ACCEPT) {
            return text("Ticket #" + ticketId + " stays closed.");
        }
        tickets.reopen(ticketId);
        tickets.addComment(ticketId, "support-copilot",
                "Reopened: " + answer.content().get("reason"));
        return text("Ticket #" + ticketId + " reopened.");
    }

    private InputRequiredResult askToConfirm(TicketDetails ticket,
            String stamp) {
        var form = ElicitFormRequest.builder(
                "Close ticket #" + ticket.id() + " \""
                        + ticket.subject() + "\"?",
                Map.of("type", "object",
                        "properties", Map.of(
                                "confirm", Map.of("type", "boolean",
                                        "title", "Yes, close it"),
                                "note", Map.of("type", "string",
                                        "title", "Resolution note")),
                        "required", List.of("confirm")))
                .build();
        return InputRequiredResult.builder()
                .elicit("confirm", form)
                .requestState(stamp)
                .build();
    }

    private CallToolOutcome close(long ticketId, String note) {
        if (note != null && !note.isBlank()) {
            tickets.addComment(ticketId, "support-copilot", note);
        }
        tickets.close(ticketId);
        return text("Ticket #" + ticketId + " closed.");
    }

    private static CallToolResult text(String message) {
        return CallToolResult.builder()
                .addContent(TextContent.builder(message).build())
                .build();
    }
}
