package dev.supporthub.copilot.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import io.modelcontextprotocol.modern.McpSchema.ElicitFormRequest;
import io.modelcontextprotocol.modern.McpSchema.ElicitResult;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;

class FormAnswersTest {

    private final Approvals approvals = new Approvals();
    private final FormAnswers answers = new FormAnswers(approvals);

    private final ElicitFormRequest confirmForm = ElicitFormRequest.builder(
            "Close ticket #4?",
            Map.of("type", "object", "properties",
                    Map.of("confirm", Map.of("type", "boolean")))).build();

    private final ToolContext conversation = new ToolContext(Map.of("conversationId", "c1"));

    @Test
    void declinesWhenNobodyApproved() {
        ElicitResult result = answers.answer(confirmForm, conversation);
        assertThat(result.action()).isEqualTo(ElicitResult.Action.DECLINE);
    }

    @Test
    void acceptsWhileTheAgentsApprovalIsOpen() {
        ElicitResult result = approvals.during("c1",
                () -> answers.answer(confirmForm, conversation));
        assertThat(result.action()).isEqualTo(ElicitResult.Action.ACCEPT);
        assertThat(result.content()).containsEntry("confirm", true);
    }

    @Test
    void approvalOfAnotherConversationDoesNotCount() {
        ElicitResult result = approvals.during("c2",
                () -> answers.answer(confirmForm, conversation));
        assertThat(result.action()).isEqualTo(ElicitResult.Action.DECLINE);
    }
}
