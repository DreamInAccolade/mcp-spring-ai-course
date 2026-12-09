package dev.supporthub.async;

import java.time.Duration;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class StatusTools {

    @McpTool(name = "service_status",
            description = "Current status of a SupportHub service",
            annotations = @McpAnnotations(readOnlyHint = true,
                    destructiveHint = false))
    public Mono<String> serviceStatus(
            @McpToolParam(description = "Service name, e.g. billing")
            String service) {
        return Mono.delay(Duration.ofMillis(300))
                .map(tick -> service + " is operational");
    }
}
