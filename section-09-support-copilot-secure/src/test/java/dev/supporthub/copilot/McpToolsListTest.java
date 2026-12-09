package dev.supporthub.copilot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Lecture 8.1: needs SupportHub (section 7) running on :8080. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@EnabledIfEnvironmentVariable(named = "ANTHROPIC_API_KEY", matches = ".+")
class McpToolsListTest {

    @Autowired
    SyncMcpToolCallbackProvider mcpTools;

    @Test
    void listsSupportHubTools() {
        var names = Arrays.stream(mcpTools.getToolCallbacks())
                .map(t -> t.getToolDefinition().name())
                .sorted()
                .toList();
        names.forEach(System.out::println);
        assertThat(names).contains("supporthub_get_ticket",
                "supporthub_search_tickets", "supporthub_close_ticket");
        assertThat(names).allMatch(n -> n.startsWith("supporthub_"));
    }
}
