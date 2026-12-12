package dev.supporthub.mcp.sla;

import dev.supporthub.mcp.customer.Plan;
import dev.supporthub.mcp.ticket.Priority;
import jakarta.persistence.*;

@Entity
public class SlaPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Plan plan;

    @Enumerated(EnumType.STRING)
    private Priority priority;

    private int resolveHours;

    protected SlaPolicy() { }

    public Plan getPlan() { return plan; }
    public Priority getPriority() { return priority; }
    public int getResolveHours() { return resolveHours; }
}
