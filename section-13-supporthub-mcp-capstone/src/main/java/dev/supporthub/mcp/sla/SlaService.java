package dev.supporthub.mcp.sla;

import dev.supporthub.mcp.customer.Plan;
import dev.supporthub.mcp.ticket.Priority;
import dev.supporthub.mcp.ticket.Status;
import dev.supporthub.mcp.ticket.Ticket;
import dev.supporthub.mcp.ticket.TicketNotFoundException;
import dev.supporthub.mcp.ticket.TicketRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SlaService {

    static final int MAX_EXTENSION_HOURS = 72;

    /** Same as the reason column in V3__sla.sql. */
    static final int MAX_REASON_LENGTH = 300;

    private final TicketRepository tickets;
    private final SlaPolicyRepository policies;
    private final SlaExtensionRepository extensions;
    private final Clock clock;

    public SlaService(TicketRepository tickets,
                      SlaPolicyRepository policies,
                      SlaExtensionRepository extensions, Clock clock) {
        this.tickets = tickets;
        this.policies = policies;
        this.extensions = extensions;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public SlaStatus status(long ticketId) {
        Ticket ticket = find(ticketId);
        return statusOf(ticket, targets(),
                extraHours(List.of(ticket)));
    }

    /** Active tickets that are at risk or breached, most urgent first. */
    @Transactional(readOnly = true)
    public List<SlaStatus> atRisk(int limit) {
        List<Ticket> active = tickets.findAll().stream()
                .filter(SlaService::isActive).toList();
        Map<String, Integer> targets = targets();
        Map<Long, Integer> extra = extraHours(active);
        return active.stream()
                .map(t -> statusOf(t, targets, extra))
                .filter(s -> s.state() == SlaState.AT_RISK
                        || s.state() == SlaState.BREACHED)
                .sorted(Comparator.comparing(SlaStatus::dueAt))
                .limit(Math.clamp(limit, 1, 50))
                .toList();
    }

    public SlaStatus extend(long ticketId, int hours, String reason) {
        Ticket ticket = find(ticketId);
        if (!isActive(ticket)) {
            throw new IllegalStateException("Ticket " + ticketId + " is "
                    + ticket.getStatus() + ". Its SLA clock has stopped,"
                    + " so there is nothing to extend.");
        }
        if (hours < 1 || hours > MAX_EXTENSION_HOURS) {
            throw new IllegalArgumentException("hours must be between 1"
                    + " and " + MAX_EXTENSION_HOURS + ", got " + hours);
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A reason is required:"
                    + " say why the customer agreed to wait.");
        }
        if (reason.strip().length() > MAX_REASON_LENGTH) {
            throw new IllegalArgumentException("The reason is too long:"
                    + " at most " + MAX_REASON_LENGTH + " characters.");
        }
        extensions.save(new SlaExtension(ticketId, hours,
                reason.strip(), caller()));
        return statusOf(ticket, targets(), extraHours(List.of(ticket)));
    }

    /** The policy table, for the sla://policy resource. */
    @Transactional(readOnly = true)
    public List<SlaPolicy> policy() {
        return policies.findAll().stream()
                .sorted(Comparator.comparing(SlaPolicy::getPlan).reversed()
                        .thenComparing(Comparator.comparing(
                                SlaPolicy::getPriority).reversed()))
                .toList();
    }

    private SlaStatus statusOf(Ticket t, Map<String, Integer> targets,
                               Map<Long, Integer> extraByTicket) {
        Plan plan = t.getCustomer().getPlan();
        int target = targets.get(key(plan, t.getPriority()));
        int extra = extraByTicket.getOrDefault(t.getId(), 0);
        Instant now = clock.instant();
        Instant dueAt = SlaCalculator.dueAt(t.getCreatedAt(), target, extra);
        // Shortcut: the last update stands in for "resolved at". A
        // comment on a closed ticket moves it. A real system would
        // store the resolution time in its own column.
        Instant finishedAt = isActive(t) ? null : t.getUpdatedAt();
        long minutesLeft = finishedAt != null ? 0
                : Duration.between(now, dueAt).toMinutes();
        return new SlaStatus(t.getId(), t.getSubject(),
                t.getCustomer().getName(), plan, t.getPriority(),
                t.getStatus(), target, extra, dueAt, minutesLeft,
                SlaCalculator.state(t.getCreatedAt(), dueAt,
                        finishedAt, now));
    }

    private Map<String, Integer> targets() {
        return policies.findAll().stream().collect(Collectors.toMap(
                p -> key(p.getPlan(), p.getPriority()),
                SlaPolicy::getResolveHours));
    }

    private Map<Long, Integer> extraHours(List<Ticket> list) {
        List<Long> ids = list.stream().map(Ticket::getId).toList();
        return extensions.findByTicketIdIn(ids).stream()
                .collect(Collectors.groupingBy(SlaExtension::getTicketId,
                        Collectors.summingInt(SlaExtension::getHours)));
    }

    private Ticket find(long id) {
        return tickets.findById(id)
                .orElseThrow(() -> new TicketNotFoundException(id));
    }

    private static boolean isActive(Ticket t) {
        return t.getStatus() == Status.OPEN
                || t.getStatus() == Status.IN_PROGRESS;
    }

    private static String key(Plan plan, Priority priority) {
        return plan + "/" + priority;
    }

    private static String caller() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? "anonymous" : auth.getName();
    }
}
