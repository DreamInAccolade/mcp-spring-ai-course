package dev.supporthub.mcp.ticket;

import dev.supporthub.mcp.customer.Customer;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Customer customer;

    private String subject;
    private String description;

    @Enumerated(EnumType.STRING)
    private Status status = Status.OPEN;

    @Enumerated(EnumType.STRING)
    private Priority priority = Priority.MEDIUM;

    private String assignee;
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL)
    @OrderBy("createdAt")
    private List<TicketComment> comments = new ArrayList<>();

    protected Ticket() { }

    public Ticket(Customer customer, String subject, String description,
                  Priority priority) {
        this.customer = customer;
        this.subject = subject;
        this.description = description;
        this.priority = priority != null ? priority : Priority.MEDIUM;
    }

    public void assignTo(String agent) {
        this.assignee = agent;
        if (status == Status.OPEN) status = Status.IN_PROGRESS;
        touch();
    }

    public TicketComment addComment(String author, String body) {
        TicketComment comment = new TicketComment(this, author, body);
        comments.add(comment);
        touch();
        return comment;
    }

    public void close() {
        this.status = Status.CLOSED;
        touch();
    }

    public void reopen() {
        this.status = assignee == null ? Status.OPEN : Status.IN_PROGRESS;
        touch();
    }

    private void touch() { this.updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public Customer getCustomer() { return customer; }
    public String getSubject() { return subject; }
    public String getDescription() { return description; }
    public Status getStatus() { return status; }
    public Priority getPriority() { return priority; }
    public String getAssignee() { return assignee; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<TicketComment> getComments() { return comments; }
}
