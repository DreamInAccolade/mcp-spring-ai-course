package dev.supporthub.copilot.mcp;

import io.modelcontextprotocol.modern.client.SubscriptionEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.mcp.modern.client.McpModernConnectionInfo;
import org.springframework.ai.mcp.modern.client.SyncModernMcpChangeListener;
import org.springframework.stereotype.Component;

/** Logs what servers report on their listen streams (listen: true). */
@Component
class ToolChangeLogger implements SyncModernMcpChangeListener {

    private static final Logger log = LoggerFactory.getLogger(ToolChangeLogger.class);

    @Override
    public void streamEstablished(McpModernConnectionInfo connection) {
        log.info("Listening to {}", connection.name());
    }

    @Override
    public void changed(McpModernConnectionInfo connection, SubscriptionEvent event) {
        log.info("{} reports a change: {}", connection.name(),
                event.getClass().getSimpleName());
    }
}
