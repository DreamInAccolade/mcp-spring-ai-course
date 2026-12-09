package dev.supporthub.mcp.ticket;

public record TicketSummary(long id, String subject, String customer,
                            Status status, Priority priority,
                            String assignee) {

    static TicketSummary of(Ticket t) {
        return new TicketSummary(t.getId(), t.getSubject(),
                t.getCustomer().getName(), t.getStatus(),
                t.getPriority(), t.getAssignee());
    }
}
