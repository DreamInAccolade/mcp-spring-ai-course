package dev.supporthub.mcp.tools;

import org.springframework.security.access.prepost.PreAuthorize;
import dev.supporthub.mcp.ticket.*;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class TicketTools {

    private final TicketService tickets;

    public TicketTools(TicketService tickets) {
        this.tickets = tickets;
    }

    @PreAuthorize("hasAuthority('SCOPE_tickets.read')")
    @McpTool(name = "search_tickets",
            description = """
                    Search help desk tickets. All filters are optional \
                    and combined with AND. Results are sorted by \
                    priority (most urgent first), then newest first. \
                    Returns short summaries; call get_ticket for the \
                    full description and comments.""",
            annotations = @McpAnnotations(readOnlyHint = true,
                    destructiveHint = false, openWorldHint = false))
    public List<TicketSummary> searchTickets(
            @McpToolParam(required = false,
                    description = "Only tickets with this status")
            Status status,
            @McpToolParam(required = false,
                    description = "Only tickets with this priority")
            Priority priority,
            @McpToolParam(required = false, description = """
                    Words to find in the subject or the customer \
                    name, case-insensitive""")
            String text,
            @McpToolParam(required = false,
                    description = "Max results, 1 to 50 (default 10)")
            Integer limit) {
        return tickets.search(status, priority, text,
                limit == null ? 10 : limit);
    }

    @PreAuthorize("hasAuthority('SCOPE_tickets.read')")
    @McpTool(name = "get_ticket",
            description = """
                    Get one ticket by its numeric ID, with the full \
                    description and all comments.""",
            generateOutputSchema = true,
            annotations = @McpAnnotations(readOnlyHint = true,
                    destructiveHint = false, openWorldHint = false))
    public TicketDetails getTicket(
            @McpToolParam(description = "The ticket ID, e.g. 42")
            long id) {
        return tickets.get(id);
    }

    @PreAuthorize("hasAuthority('SCOPE_tickets.write')")
    @McpTool(name = "create_ticket",
            description = """
                    Create a new ticket for an existing customer. \
                    Use list_customers first if you are not sure of \
                    the exact customer name.""",
            annotations = @McpAnnotations(readOnlyHint = false,
                    destructiveHint = false, idempotentHint = false,
                    openWorldHint = false))
    public TicketDetails createTicket(
            @McpToolParam(description = "Exact customer name")
            String customer,
            @McpToolParam(description = "One-line summary, max 200 chars")
            String subject,
            @McpToolParam(description = "What happened, in detail")
            String description,
            @McpToolParam(required = false,
                    description = "Priority, MEDIUM if omitted")
            Priority priority) {
        return tickets.create(new NewTicket(customer, subject,
                description, priority));
    }

    @PreAuthorize("hasAuthority('SCOPE_tickets.write')")
    @McpTool(name = "assign_ticket",
            description = """
                    Assign a ticket to a support agent. An OPEN ticket \
                    moves to IN_PROGRESS. Assigning again to the same \
                    agent changes nothing.""",
            annotations = @McpAnnotations(readOnlyHint = false,
                    destructiveHint = false, idempotentHint = true,
                    openWorldHint = false))
    public TicketDetails assignTicket(
            @McpToolParam(description = "The ticket ID") long id,
            @McpToolParam(description = "Agent username, e.g. sam")
            String agent) {
        return tickets.assign(id, agent);
    }

    @PreAuthorize("hasAuthority('SCOPE_tickets.write')")
    @McpTool(name = "add_comment",
            description = "Add a comment to a ticket's conversation.",
            annotations = @McpAnnotations(readOnlyHint = false,
                    destructiveHint = false, idempotentHint = false,
                    openWorldHint = false))
    public TicketDetails addComment(
            @McpToolParam(description = "The ticket ID") long id,
            @McpToolParam(description = "Who writes it, e.g. sam")
            String author,
            @McpToolParam(description = "The comment text")
            String body) {
        return tickets.addComment(id, author, body);
    }
}
