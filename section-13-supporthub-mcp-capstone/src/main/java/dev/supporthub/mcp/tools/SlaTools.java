package dev.supporthub.mcp.tools;

import dev.supporthub.mcp.sla.SlaService;
import dev.supporthub.mcp.sla.SlaStatus;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Component;

@Component
public class SlaTools {

    private final SlaService sla;

    public SlaTools(SlaService sla) {
        this.sla = sla;
    }

    @PreAuthorize("hasAuthority('SCOPE_tickets.read')")
    @McpTool(name = "get_sla_status",
            description = """
                    Get the SLA deadline of one ticket: when it is \
                    due, the minutes left (negative when late) and \
                    the state ON_TRACK, AT_RISK, BREACHED or MET.""",
            generateOutputSchema = true,
            annotations = @McpAnnotations(readOnlyHint = true,
                    destructiveHint = false, openWorldHint = false))
    public SlaStatus getSlaStatus(
            @McpToolParam(description = "The ticket ID, e.g. 42")
            long ticketId) {
        return sla.status(ticketId);
    }

    @PreAuthorize("hasAuthority('SCOPE_tickets.read')")
    @McpTool(name = "list_sla_at_risk",
            description = """
                    List open and in-progress tickets whose SLA is \
                    AT_RISK or BREACHED, earliest deadline first. \
                    Use it to decide what to work on next.""",
            annotations = @McpAnnotations(readOnlyHint = true,
                    destructiveHint = false, openWorldHint = false))
    public List<SlaStatus> listSlaAtRisk(
            @McpToolParam(required = false,
                    description = "Max results, 1 to 50 (default 10)")
            Integer limit) {
        return sla.atRisk(limit == null ? 10 : limit);
    }

    @PreAuthorize("hasAuthority('SCOPE_sla.write')")
    @McpTool(name = "extend_sla",
            description = """
                    Give a ticket more time: moves its SLA deadline \
                    later by a number of hours. Only when the \
                    customer agreed to wait. Every extension is \
                    recorded with the reason and who granted it.""",
            annotations = @McpAnnotations(readOnlyHint = false,
                    destructiveHint = false, idempotentHint = false,
                    openWorldHint = false))
    public SlaStatus extendSla(
            @McpToolParam(description = "The ticket ID") long ticketId,
            @McpToolParam(description = "Hours to add, 1 to 72")
            int hours,
            @McpToolParam(description = """
                    Why, in one sentence, e.g. customer is away \
                    until Monday""")
            String reason) {
        return sla.extend(ticketId, hours, reason);
    }
}
