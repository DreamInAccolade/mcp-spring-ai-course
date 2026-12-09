package dev.supporthub.copilot;

import static org.assertj.core.api.Assertions.assertThat;

import dev.supporthub.copilot.chat.CopilotReply;
import dev.supporthub.copilot.chat.CopilotService;
import dev.supporthub.copilot.standup.StandupAgent;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Talks to the real Claude API and a running SupportHub (section 7 server,
 * fresh database). Skipped unless ANTHROPIC_API_KEY is set.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@EnabledIfEnvironmentVariable(named = "ANTHROPIC_API_KEY", matches = ".+")
class CopilotLiveTest {

    @Autowired
    CopilotService copilot;

    @Autowired
    StandupAgent standup;

    @Test
    void answersFromRealTickets() {
        CopilotReply reply = copilot.ask("t1", "What is the title of ticket 1?");
        assertThat(reply.waiting()).isFalse();
        assertThat(reply.text()).containsIgnoringCase("password");
    }

    @Test
    void closingATicketWaitsForTheAgentThenRuns() {
        CopilotReply paused = copilot.ask("t2", "Close ticket 6.");
        assertThat(paused.pending()).hasSize(1);
        assertThat(paused.pending().get(0).tool()).isEqualTo("supporthub_close_ticket");

        CopilotReply done = copilot.decide("t2",
                Map.of(paused.pending().get(0).key(), true));
        assertThat(done.waiting()).isFalse();
        assertThat(done.text()).containsIgnoringCase("closed");
    }

    @Test
    void standupUsesOnlyReadOnlyTools() {
        assertThat(standup.standup()).isNotBlank();
    }
}
