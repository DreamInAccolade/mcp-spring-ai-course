package dev.supporthub.mcp.sla;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class SlaExtension {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long ticketId;
    private int hours;
    private String reason;
    private String grantedBy;
    private Instant createdAt = Instant.now();

    protected SlaExtension() { }

    public SlaExtension(long ticketId, int hours, String reason,
                        String grantedBy) {
        this.ticketId = ticketId;
        this.hours = hours;
        this.reason = reason;
        this.grantedBy = grantedBy;
    }

    public Long getTicketId() { return ticketId; }
    public int getHours() { return hours; }
    public String getReason() { return reason; }
    public String getGrantedBy() { return grantedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
