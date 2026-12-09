package dev.supporthub.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.modelcontextprotocol.modern.McpSchema.*;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import dev.supporthub.mcp.ticket.Status;
import dev.supporthub.mcp.ticket.TicketService;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfig.class)
class InteractiveToolsTest {

    @LocalServerPort int port;
    @Autowired TicketService tickets;

    McpClient.SyncBuilder client() {
        return McpClient.sync(HttpClientMcpTransport
                .builder("http://localhost:" + port + "/mcp").build());
    }

    long newTicket() {
        return tickets.create(new dev.supporthub.mcp.ticket.NewTicket(
                "Pixel Garden", "Printer offline", "Since Monday", null)).id();
    }

    @Test
    void firstRoundAsksForConfirmation() {
        long id = newTicket();
        McpSyncClient c = client().formElicitation(r -> ElicitResult.cancel()).build();
        var outcome = c.tool("close_ticket").arguments(Map.of("ticketId", id)).callOnce();
        assertThat(outcome).isInstanceOf(InputRequiredResult.class);
        var ir = (InputRequiredResult) outcome;
        System.out.println("INPUT_REQUIRED " + ir);
        assertThat(ir.inputRequests()).containsKey("confirm");
        assertThat(ir.requestState()).isNotBlank().doesNotContain("@");
        assertThat(tickets.get(id).status()).isEqualTo(Status.OPEN);
    }

    @Test
    void acceptedConfirmationClosesWithNote() {
        long id = newTicket();
        List<ElicitFormRequest> asked = new CopyOnWriteArrayList<>();
        McpSyncClient c = client().formElicitation(r -> {
            asked.add(r);
            return ElicitResult.accept(Map.of("confirm", true, "note", "Driver reinstalled"));
        }).build();
        var r = c.tool("close_ticket").arguments(Map.of("ticketId", id)).call();
        assertThat(text(r)).isEqualTo("Ticket #" + id + " closed.");
        assertThat(asked).hasSize(1);
        assertThat(asked.getFirst().message()).contains("Printer offline");
        var t = tickets.get(id);
        assertThat(t.status()).isEqualTo(Status.CLOSED);
        assertThat(t.comments()).extracting(cm -> cm.body()).contains("Driver reinstalled");
    }

    @Test
    void declineKeepsTicketOpen() {
        long id = newTicket();
        McpSyncClient c = client().formElicitation(r -> ElicitResult.decline()).build();
        var r = c.tool("close_ticket").arguments(Map.of("ticketId", id)).call();
        assertThat(text(r)).contains("stays open");
        assertThat(tickets.get(id).status()).isEqualTo(Status.OPEN);
    }

    @Test
    void ticketChangedWhileUserDecidedAsksAgain() {
        long id = newTicket();
        int[] rounds = {0};
        McpSyncClient c = client().formElicitation(r -> {
            if (rounds[0]++ == 0) {   // someone edits the ticket meanwhile
                tickets.addComment(id, "kim", "Customer says it works now?");
            }
            return ElicitResult.accept(Map.of("confirm", true));
        }).build();
        var r = c.tool("close_ticket").arguments(Map.of("ticketId", id)).call();
        assertThat(text(r)).contains("closed");
        assertThat(rounds[0]).isEqualTo(2);
    }

    @Test
    void tamperedStateIsRejected() {
        long id = newTicket();
        McpSyncClient c = client().formElicitation(r -> ElicitResult.cancel()).build();
        var first = (InputRequiredResult) c.tool("close_ticket")
                .arguments(Map.of("ticketId", id)).callOnce();
        String forged = first.requestState().substring(0, first.requestState().length() - 2) + "xx";
        var retry = c.tool("close_ticket").arguments(Map.of("ticketId", id))
                .inputResponses(Map.of("confirm", Map.of("action", "accept",
                        "content", Map.of("confirm", true))))
                .requestState(forged);
        Object outcome;
        try { outcome = retry.callOnce(); } catch (RuntimeException e) { outcome = e; }
        System.out.println("TAMPERED -> " + outcome);
        assertThat(tickets.get(id).status()).isEqualTo(Status.OPEN);
    }

    @Test
    void stateFromAnotherTicketDoesNotClose() {
        long a = newTicket(), b = newTicket();
        McpSyncClient c = client().formElicitation(r -> ElicitResult.cancel()).build();
        var first = (InputRequiredResult) c.tool("close_ticket")
                .arguments(Map.of("ticketId", a)).callOnce();
        var outcome = c.tool("close_ticket").arguments(Map.of("ticketId", b))
                .inputResponses(Map.of("confirm", Map.of("action", "accept",
                        "content", Map.of("confirm", true))))
                .requestState(first.requestState()).callOnce();
        System.out.println("SWAPPED -> " + outcome);
        assertThat(outcome).isInstanceOf(InputRequiredResult.class);
        assertThat(tickets.get(b).status()).isEqualTo(Status.OPEN);
    }

    @Test
    void clientWithoutFormsGetsFallback() {
        long id = newTicket();
        McpSyncClient c = client().build();
        var r = c.tool("close_ticket").arguments(Map.of("ticketId", id)).call();
        assertThat(text(r)).contains("confirmed=true");
        assertThat(tickets.get(id).status()).isEqualTo(Status.OPEN);
        var r2 = c.tool("close_ticket").arguments(Map.of("ticketId", id, "confirmed", true)).call();
        assertThat(text(r2)).contains("closed");
    }

    @Test
    void reopenRequiresForms() {
        long id = newTicket();
        tickets.close(id);
        McpSyncClient noForms = client().build();
        assertThatThrownBy(() -> noForms.tool("reopen_ticket")
                .arguments(Map.of("ticketId", id)).call())
                .satisfies(e -> System.out.println("NOFORMS -> " + e));
        McpSyncClient c = client().formElicitation(r ->
                ElicitResult.accept(Map.of("reason", "Printer offline again"))).build();
        var r = c.tool("reopen_ticket").arguments(Map.of("ticketId", id)).call();
        assertThat(text(r)).contains("reopened");
        assertThat(tickets.get(id).status()).isEqualTo(Status.OPEN);
    }

    String text(CallToolResult r) {
        return ((TextContent) r.content().getFirst()).text();
    }
}
