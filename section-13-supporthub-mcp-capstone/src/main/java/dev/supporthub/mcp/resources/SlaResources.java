package dev.supporthub.mcp.resources;

import dev.supporthub.mcp.sla.SlaPolicy;
import dev.supporthub.mcp.sla.SlaService;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.stereotype.Component;

@Component
public class SlaResources {

    private final SlaService sla;

    public SlaResources(SlaService sla) {
        this.sla = sla;
    }

    @McpResource(uri = "sla://policy", name = "sla-policy",
            description = """
                    Hours allowed to resolve a ticket, by customer \
                    plan and ticket priority""",
            mimeType = "text/markdown")
    public String policy() {
        var md = new StringBuilder("""
                # SupportHub SLA policy

                Hours to resolve a ticket, counted from its creation.
                A ticket is AT_RISK when less than a quarter of the
                time is left.

                | Plan | Priority | Hours |
                | --- | --- | --- |
                """);
        for (SlaPolicy p : sla.policy()) {
            md.append("| ").append(p.getPlan()).append(" | ")
              .append(p.getPriority()).append(" | ")
              .append(p.getResolveHours()).append(" |\n");
        }
        return md.toString();
    }
}
