package dev.supporthub.copilot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Evals: does the model pick the right tool for a sentence?
 * The tools are replaced by spies that record the call and run
 * nothing, so these tests never change a ticket. Needs SupportHub on :8080 and
 * ANTHROPIC_API_KEY (real, paid calls: about 10 small requests).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = "spring.ai.tools.confirmation.tools=")
@EnabledIfEnvironmentVariable(named = "ANTHROPIC_API_KEY", matches = ".+")
class ToolChoiceEvalTest {

    @Autowired
    ChatModel model;

    @Autowired
    SyncMcpToolCallbackProvider mcpTools;

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(delimiter = '|', textBlock = """
            Which tickets are still open?           | search_tickets
            Show me ticket 4 with its comments      | get_ticket
            Who are our customers?                  | list_customers
            Give ticket 3 to lee                    | assign_ticket
            Close ticket 5, the customer confirmed  | close_ticket
            Move all of sam's tickets to kim        | bulk_reassign
            Note on ticket 2: waiting for logs      | add_comment
            Thanks, that's all for today!           | none
            """)
    void picksTheRightTool(String sentence, String expected) {
        List<Call> calls = choose(sentence);

        if (expected.equals("none")) {
            assertThat(calls).isEmpty();
        }
        else {
            assertThat(calls).isNotEmpty();
            assertThat(calls.getFirst().name())
                    .isEqualTo("supporthub_" + expected);
        }
    }

    @Test
    void fillsArgumentsFromTheSentence() {
        Call call = choose("Any urgent tickets still open?").getFirst();

        assertThat(call.name()).isEqualTo("supporthub_search_tickets");
        assertThat(call.arguments())
                .contains("\"OPEN\"").contains("\"URGENT\"");
    }

    /** Asks the model, with spy tools that record instead of run. */
    List<Call> choose(String sentence) {
        List<Call> calls = new ArrayList<>();
        List<ToolCallback> spies =
                Arrays.stream(mcpTools.getToolCallbacks())
                .<ToolCallback>map(real -> new SpyTool(real, calls))
                .toList();
        ChatClient.create(model).prompt()
                .system(CopilotConfig.SYSTEM_PROMPT)
                .user(sentence)
                .tools(spies)
                .call()
                .content();
        return calls;
    }

    record Call(String name, String arguments) {
    }

    record SpyTool(ToolCallback real, List<Call> calls)
            implements ToolCallback {

        @Override
        public ToolDefinition getToolDefinition() {
            return real.getToolDefinition();
        }

        @Override
        public String call(String arguments) {
            calls.add(new Call(getToolDefinition().name(), arguments));
            return "{\"status\":\"recorded by the eval, not executed\"}";
        }
    }
}
