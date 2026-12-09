package dev.supporthub.mcp.ticket;

import dev.supporthub.mcp.customer.Customer;
import dev.supporthub.mcp.customer.CustomerRepository;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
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

    public TicketDetails create(String customerName, String subject,
                                String description, Priority priority) {
        Customer customer = customers.findByNameIgnoreCase(customerName)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown customer: " + customerName));
        Ticket ticket = new Ticket(customer, subject, description,
                priority);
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

    private Ticket find(long id) {
        return tickets.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));
    }
}
