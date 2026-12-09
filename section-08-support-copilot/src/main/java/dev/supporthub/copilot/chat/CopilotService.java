package dev.supporthub.copilot.chat;

import dev.supporthub.copilot.mcp.Approvals;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.model.tool.ToolCallDecision;
import org.springframework.ai.model.tool.ToolCallDecisions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class CopilotService {

    private final ChatClient chat;
    private final ChatMemory memory;
    private final SyncMcpToolCallbackProvider mcpTools;
    private final ToolCallingManager toolCalls;
    private final Approvals approvals;
    private final Map<String, ChatResponse> paused = new ConcurrentHashMap<>();

    CopilotService(ChatClient chat, ChatMemory memory,
            SyncMcpToolCallbackProvider mcpTools,
            ToolCallingManager toolCalls, Approvals approvals) {
        this.chat = chat;
        this.memory = memory;
        this.mcpTools = mcpTools;
        this.toolCalls = toolCalls;
        this.approvals = approvals;
    }

    public CopilotReply ask(String conversationId, String message) {
        ChatResponse response = chat.prompt()
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .toolContext(Map.of("conversationId", conversationId))
                .call()
                .chatResponse();
        return reply(conversationId, response);
    }

    public Flux<ServerSentEvent<Object>> stream(String conversationId, String message) {
        return chat.prompt()
                .user(message)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .toolContext(Map.of("conversationId", conversationId))
                .stream()
                .chatResponse()
                .filter(chunk -> ToolCallDecisions.isAwaitingDecision(chunk)
                        || !text(chunk).isEmpty())
                .map(chunk -> ToolCallDecisions.isAwaitingDecision(chunk)
                        ? event("pending", reply(conversationId, chunk))
                        : event("text", text(chunk)));
    }

    private static String text(ChatResponse chunk) {
        String text = chunk.getResult() == null ? null
                : chunk.getResult().getOutput().getText();
        return text == null ? "" : text;
    }

    private static ServerSentEvent<Object> event(String name, Object data) {
        return ServerSentEvent.builder(data).event(name).build();
    }

    /** Runs the paused tool calls as the agent decided, then lets Claude finish. */
    public CopilotReply decide(String conversationId, Map<String, Boolean> decisions) {
        ChatResponse waiting = paused.remove(conversationId);
        if (waiting == null) {
            throw new IllegalStateException("Nothing is waiting for a decision.");
        }
        // Every call of the paused reply needs a decision. Calls that need
        // no confirmation run; the others run only if the agent allowed them.
        List<String> needsOk = ToolCallDecisions.awaitingDecision(waiting);
        List<ToolCallDecision> list = new ArrayList<>();
        for (String key : ToolCallDecisions.toolCallKeys(waiting.getResult().getOutput())) {
            boolean allowed = !needsOk.contains(key)
                    || Boolean.TRUE.equals(decisions.get(key));
            list.add(allowed ? ToolCallDecision.allow(key)
                    : ToolCallDecision.deny(key, "The agent said no. Do not retry."));
        }
        Map<String, Object> context = Map.of("conversationId", conversationId);
        Prompt prompt = new Prompt(memory.get(conversationId),
                ToolCallingChatOptions.builder()
                        .toolCallbacks(List.of(mcpTools.getToolCallbacks()))
                        .toolContext(context)
                        .build());

        ToolExecutionResult result = approvals.during(conversationId,
                () -> toolCalls.executeToolCalls(prompt, waiting,
                        new ToolCallDecisions(list)));

        List<Message> history = result.conversationHistory();
        Message toolResults = history.get(history.size() - 1);
        ChatResponse response = chat.prompt()
                .messages(toolResults)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .toolContext(context)
                .call()
                .chatResponse();
        return reply(conversationId, response);
    }

    private CopilotReply reply(String conversationId, ChatResponse response) {
        List<String> keys = ToolCallDecisions.awaitingDecision(response);
        AssistantMessage output = response.getResult().getOutput();
        if (keys.isEmpty()) {
            return CopilotReply.answer(output.getText());
        }
        paused.put(conversationId, response);
        List<String> allKeys = ToolCallDecisions.toolCallKeys(output);
        List<CopilotReply.PendingCall> pending = new ArrayList<>();
        for (int i = 0; i < allKeys.size(); i++) {
            if (keys.contains(allKeys.get(i))) {
                AssistantMessage.ToolCall call = output.getToolCalls().get(i);
                pending.add(new CopilotReply.PendingCall(allKeys.get(i),
                        call.name(), call.arguments()));
            }
        }
        return new CopilotReply(output.getText(), pending);
    }
}
