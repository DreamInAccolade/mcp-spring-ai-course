package dev.supporthub.mcp.ticket;

public class TicketNotFoundException extends RuntimeException {

    public TicketNotFoundException(long id) {
        super("Ticket " + id + " not found");
    }
}
