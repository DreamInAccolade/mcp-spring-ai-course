package dev.supporthub.copilot.chat;

import java.util.List;

/** What the copilot sends back: an answer, or tool calls waiting for the agent's OK. */
public record CopilotReply(String text, List<PendingCall> pending) {

    public record PendingCall(String key, String tool, String arguments) {
    }

    static CopilotReply answer(String text) {
        return new CopilotReply(text, List.of());
    }

    public boolean waiting() {
        return !pending.isEmpty();
    }
}
