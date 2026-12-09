package dev.supporthub.mcp.ticket;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class TicketComment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Ticket ticket;

    private String author;
    private String body;
    private Instant createdAt = Instant.now();

    protected TicketComment() { }

    TicketComment(Ticket ticket, String author, String body) {
        this.ticket = ticket;
        this.author = author;
        this.body = body;
    }

    public Long getId() { return id; }
    public String getAuthor() { return author; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
}
