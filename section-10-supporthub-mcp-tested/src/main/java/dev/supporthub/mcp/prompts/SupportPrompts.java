package dev.supporthub.mcp.prompts;

import io.modelcontextprotocol.modern.McpException;
import dev.supporthub.mcp.resources.ReportResources;
import dev.supporthub.mcp.ticket.TicketDetails;
import dev.supporthub.mcp.ticket.TicketService;
import io.modelcontextprotocol.spec.McpSchema.*;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpArg;
import org.springframework.ai.mcp.annotation.McpPrompt;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class SupportPrompts {

    private final TicketService tickets;
    private final ReportResources reports;
    private final JsonMapper json;

    public SupportPrompts(TicketService tickets, ReportResources reports,
                          JsonMapper json) {
        this.tickets = tickets;
        this.reports = reports;
        this.json = json;
    }

    @McpPrompt(name = "triage-ticket", title = "Triage a ticket",
            description = "Suggest priority, assignee and next step")
    public GetPromptResult triageTicket(
            @McpArg(name = "ticketId", description = "The ticket ID",
                    required = true) String ticketId) {
        TicketDetails t = tickets.get(parseId(ticketId));
        String text = """
                You are a senior support engineer. Triage this ticket:
                1. Is the priority right? Suggest LOW to URGENT.
                2. Which kind of agent should own it?
                3. What is the first thing to check?
                Answer in three short bullet points.

                Ticket:
                %s""".formatted(json.writeValueAsString(t));
        return new GetPromptResult("Triage ticket " + ticketId,
                List.of(new PromptMessage(Role.USER,
                        new TextContent(text))));
    }

    @McpPrompt(name = "weekly-summary", title = "Weekly summary",
            description = "Summarize this week's tickets for the team")
    public GetPromptResult weeklySummary() {
        var report = new EmbeddedResource(null,
                new TextResourceContents("reports://weekly.csv",
                        "text/csv", reports.weeklyCsv()));
        return new GetPromptResult("Weekly summary", List.of(
                new PromptMessage(Role.USER, report),
                new PromptMessage(Role.USER, new TextContent("""
                        Using the attached weekly report, write a \
                        five-line summary for the support team: \
                        volume, urgent items, unassigned tickets, \
                        and one recommendation."""))));
    }

    @McpPrompt(name = "reply-to-customer", title = "Reply to a customer",
            description = "Draft a friendly reply for a ticket")
    public GetPromptResult replyToCustomer(
            @McpArg(name = "customer", description = "Customer name",
                    required = true) String customer,
            @McpArg(name = "ticketId", description = "The ticket ID",
                    required = true) String ticketId) {
        TicketDetails t = tickets.get(parseId(ticketId));
        String text = """
                Draft a short, friendly reply to %s about ticket %d \
                ("%s"). Current status: %s. Do not promise dates. \
                End with an offer to help further.""".formatted(
                customer, t.id(), t.subject(), t.status());
        return new GetPromptResult("Reply to " + customer,
                List.of(new PromptMessage(Role.USER,
                        new TextContent(text))));
    }

    private static long parseId(String ticketId) {
        if (ticketId == null || !ticketId.strip().matches("\\d+")) {
            throw McpException.invalidParams(
                    "ticketId must be a number, e.g. 4");
        }
        return Long.parseLong(ticketId.strip());
    }
}
