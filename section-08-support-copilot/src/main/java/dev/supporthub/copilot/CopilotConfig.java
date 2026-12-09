package dev.supporthub.copilot;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class CopilotConfig {

    static final String SYSTEM_PROMPT = """
            You are Support Copilot, an assistant for help desk agents.
            Use the SupportHub tools to look up real tickets and customers.
            Never invent ticket numbers, names or statuses.
            Keep answers short: a sentence or a small list.
            """;

    @Bean
    ChatClient copilotChatClient(ChatClient.Builder builder,
            SyncMcpToolCallbackProvider mcpTools, ChatMemory memory) {
        return builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultToolCallbacks(mcpTools)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(memory).build())
                .build();
    }
}
