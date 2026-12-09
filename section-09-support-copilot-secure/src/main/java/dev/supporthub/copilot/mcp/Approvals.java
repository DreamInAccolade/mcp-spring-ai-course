package dev.supporthub.copilot.mcp;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Remembers which conversations are running tool calls the agent
 * just allowed, so a server's confirmation form can be answered.
 */
@Component
public class Approvals {

    private final Set<String> open = ConcurrentHashMap.newKeySet();

    public <T> T during(String conversationId, Supplier<T> work) {
        open.add(conversationId);
        try {
            return work.get();
        }
        finally {
            open.remove(conversationId);
        }
    }

    public boolean isOpen(String conversationId) {
        return conversationId != null && open.contains(conversationId);
    }
}
