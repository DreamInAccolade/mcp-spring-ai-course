package dev.supporthub.mcp.ticket;

import java.time.Instant;
import java.util.List;

public record TicketDetails(long id, String subject, String description,
                            String customer, Status status,
                            Priority priority, String assignee,
                            Instant createdAt, List<Comment> comments) {

    public record Comment(String author, String body, Instant createdAt) { }

    static TicketDetails of(Ticket t) {
        var comments = t.getComments().stream()
                .map(c -> new Comment(c.getAuthor(), c.getBody(),
                        c.getCreatedAt()))
                .toList();
        return new TicketDetails(t.getId(), t.getSubject(),
                t.getDescription(), t.getCustomer().getName(),
                t.getStatus(), t.getPriority(), t.getAssignee(),
                t.getCreatedAt(), comments);
    }
}
