package dev.supporthub.mcp.ticket;

import dev.supporthub.mcp.customer.Customer;
import dev.supporthub.mcp.customer.CustomerRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;

@Service
@Validated
@Transactional
public class TicketService {

    private final TicketRepository tickets;
    private final CustomerRepository customers;

    public TicketService(TicketRepository tickets,
                         CustomerRepository customers) {
        this.tickets = tickets;
        this.customers = customers;
    }

    @Transactional(readOnly = true)
    public List<TicketSummary> search(Status status, Priority priority,
                                      String text, int limit) {
        int max = Math.clamp(limit, 1, 50);
        String words = text == null ? "" : text.strip();
        return tickets.search(status, priority, words, Limit.of(max))
                .stream().map(TicketSummary::of).toList();
    }

    @Transactional(readOnly = true)
    public TicketDetails get(long id) {
        return TicketDetails.of(find(id));
    }

    public TicketDetails create(@Valid NewTicket request) {
        Customer customer = customers
                .findByNameIgnoreCase(request.customer())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown customer: " + request.customer()
                        + ". Call list_customers for valid names."));
        Ticket ticket = new Ticket(customer, request.subject(),
                request.description(), request.priority());
        return TicketDetails.of(tickets.save(ticket));
    }

    public TicketDetails assign(long id, String agent) {
        Ticket ticket = find(id);
        ticket.assignTo(agent);
        return TicketDetails.of(ticket);
    }

    public TicketDetails addComment(long id, String author, String body) {
        Ticket ticket = find(id);
        ticket.addComment(author, body);
        return TicketDetails.of(tickets.saveAndFlush(ticket));
    }

    public TicketDetails close(long id) {
        Ticket ticket = find(id);
        ticket.close();
        return TicketDetails.of(ticket);
    }

    public TicketDetails reopen(long id) {
        Ticket ticket = find(id);
        ticket.reopen();
        return TicketDetails.of(ticket);
    }

    /** Identifies a ticket in its current version, e.g. "4@2026-12-09T10:15:00Z". */
    @Transactional(readOnly = true)
    public String versionStamp(long id) {
        return id + "@" + find(id).getUpdatedAt();
    }

    @Transactional(readOnly = true)
    public List<Long> activeTicketIds(String agent) {
        return tickets.findByAssigneeAndStatusNotOrderById(agent,
                Status.CLOSED).stream().map(Ticket::getId).toList();
    }

    @Transactional(readOnly = true)
    public List<TicketSummary> createdSince(Instant since) {
        return tickets.findByCreatedAtAfterOrderById(since).stream()
                .map(TicketSummary::of).toList();
    }

    @Transactional(readOnly = true)
    public List<Long> openTicketIds() {
        return tickets.findByStatusOrderById(Status.OPEN).stream()
                .map(Ticket::getId).toList();
    }

    private Ticket find(long id) {
        return tickets.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));
    }
}
