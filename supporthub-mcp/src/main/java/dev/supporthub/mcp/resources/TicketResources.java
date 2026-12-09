package dev.supporthub.mcp.resources;

import dev.supporthub.mcp.ticket.TicketService;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class TicketResources {

    private final TicketService tickets;
    private final JsonMapper json;

    public TicketResources(TicketService tickets, JsonMapper json) {
        this.tickets = tickets;
        this.json = json;
    }

    @McpResource(uri = "ticket://{id}", name = "ticket",
            description = "One ticket with all its comments, as JSON",
            mimeType = "application/json")
    public String ticket(String id) {
        return json.writeValueAsString(tickets.get(Long.parseLong(id)));
    }
}
