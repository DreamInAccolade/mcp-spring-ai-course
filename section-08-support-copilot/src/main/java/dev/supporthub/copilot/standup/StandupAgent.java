package dev.supporthub.copilot.standup;

import java.util.Arrays;
import java.util.Set;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.stereotype.Component;

/** Lab 8.10: a read-only agent that writes the team's daily standup. */
@Component
public class StandupAgent {

    static final Set<String> READ_ONLY_TOOLS = Set.of(
            "supporthub_search_tickets",
            "supporthub_get_ticket",
            "supporthub_list_customers");

    private static final String PROMPT = """
            Write today's help desk standup.
            1. Open tickets by priority, highest first.
            2. Who works on what (assignee and ticket ids).
            3. Risks: HIGH tickets nobody is assigned to.
            Use only what the tools return. At most 12 lines.
            """;

    private final ChatClient chat;
    private final SyncMcpToolCallbackProvider mcpTools;

    StandupAgent(ChatClient.Builder builder, SyncMcpToolCallbackProvider mcpTools) {
        this.chat = builder
                .defaultSystem("You are a concise help desk team lead.")
                .build();
        this.mcpTools = mcpTools;
    }

    public String standup() {
        ToolCallback[] readOnly = Arrays.stream(mcpTools.getToolCallbacks())
                .filter(t -> READ_ONLY_TOOLS.contains(t.getToolDefinition().name()))
                .toArray(ToolCallback[]::new);
        return chat.prompt()
                .user(PROMPT)
                .toolCallbacks(readOnly)
                .call()
                .content();
    }
}
