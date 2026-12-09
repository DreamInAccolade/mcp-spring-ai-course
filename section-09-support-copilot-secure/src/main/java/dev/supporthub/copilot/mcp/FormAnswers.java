package dev.supporthub.copilot.mcp;

import io.modelcontextprotocol.modern.McpSchema.ElicitFormRequest;
import io.modelcontextprotocol.modern.McpSchema.ElicitResult;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.mcp.annotation.McpElicitation;
import org.springframework.stereotype.Component;

/** Answers the forms SupportHub sends in the middle of a tool call. */
@Component
class FormAnswers {

    private static final Logger log = LoggerFactory.getLogger(FormAnswers.class);

    private final Approvals approvals;

    FormAnswers(Approvals approvals) {
        this.approvals = approvals;
    }

    @McpElicitation(clients = "supporthub")
    public ElicitResult answer(ElicitFormRequest request, ToolContext toolContext) {
        String conversationId = toolContext == null ? null
                : (String) toolContext.getContext().get("conversationId");
        log.info("SupportHub asks: {}", request.message());

        boolean confirmForm = request.requestedSchema()
                .get("properties") instanceof Map<?, ?> p
                && p.containsKey("confirm");
        if (confirmForm && approvals.isOpen(conversationId)) {
            return ElicitResult.accept(Map.of("confirm", true));
        }
        // Nobody approved this: say no instead of guessing.
        return ElicitResult.decline();
    }
}
