package dev.supporthub.mcp.sla;

import dev.supporthub.mcp.customer.Plan;
import dev.supporthub.mcp.ticket.Priority;
import dev.supporthub.mcp.ticket.Status;
import java.time.Instant;

/**
 * What a tool returns about one ticket. minutesLeft is negative
 * when the deadline has passed, and 0 when the ticket is finished.
 */
public record SlaStatus(long ticketId, String subject, String customer,
                        Plan plan, Priority priority, Status status,
                        int targetHours, int extraHours, Instant dueAt,
                        long minutesLeft, SlaState state) {
}
