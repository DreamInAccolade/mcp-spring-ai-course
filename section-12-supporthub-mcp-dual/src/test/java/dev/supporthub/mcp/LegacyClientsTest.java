package dev.supporthub.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import dev.supporthub.mcp.ticket.NewTicket;
import dev.supporthub.mcp.ticket.Status;
import dev.supporthub.mcp.ticket.TicketService;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.ClientCapabilities;
import io.modelcontextprotocol.spec.McpSchema.ElicitRequest;
import io.modelcontextprotocol.spec.McpSchema.ElicitResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/**
 * Lecture 12.2: the same application, started with
 * protocol=STREAMABLE, serves clients of the 2025 protocol.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.ai.mcp.server.protocol=STREAMABLE")
@Import(TestcontainersConfig.class)
class LegacyClientsTest {

    @LocalServerPort int port;
    @Autowired TicketService tickets;

    McpClient.SyncSpec client() {
        return McpClient.sync(HttpClientStreamableHttpTransport
                .builder("http://localhost:" + port).build());
    }

    @Test
    void legacyClientSeesTheSameCoreTools() {
        McpSyncClient c = client().build();
        c.initialize();
        assertThat(c.listTools().tools()).extracting(Tool::name)
                .contains("search_tickets", "get_ticket",
                        "create_ticket", "close_ticket")
                // needs the modern protocol: left out here
                .doesNotContain("reopen_ticket");
        var r = c.callTool(new CallToolRequest("get_ticket",
                Map.of("id", 1)));
        assertThat(r.isError()).isFalse();
        c.close();
    }

    @Test
    void closeTicketAsksOnTheOpenSession() {
        long id = tickets.create(new NewTicket("Pixel Garden",
                "Legacy printer", "Since Monday", null)).id();
        List<ElicitRequest> asked = new CopyOnWriteArrayList<>();
        McpSyncClient c = client()
                .capabilities(ClientCapabilities.builder()
                        .elicitation().build())
                .elicitation(request -> {
                    asked.add(request);
                    return new ElicitResult(ElicitResult.Action.ACCEPT,
                            Map.of("confirm", true, "note", "Replaced"));
                })
                .build();
        c.initialize();
        var r = c.callTool(new CallToolRequest("close_ticket",
                Map.of("ticketId", id)));
        assertThat(((TextContent) r.content().getFirst()).text())
                .isEqualTo("Ticket #" + id + " closed.");
        assertThat(asked).hasSize(1);
        assertThat(asked.getFirst().message()).contains("Legacy printer");
        assertThat(tickets.get(id).status()).isEqualTo(Status.CLOSED);
        c.close();
    }

    @Test
    void clientWithoutElicitationCannotClose() {
        long id = tickets.create(new NewTicket("Pixel Garden",
                "Legacy scanner", "Broken", null)).id();
        McpSyncClient c = client().build();
        c.initialize();
        var r = c.callTool(new CallToolRequest("close_ticket",
                Map.of("ticketId", id)));
        assertThat(((TextContent) r.content().getFirst()).text())
                .contains("stays open");
        assertThat(tickets.get(id).status()).isEqualTo(Status.OPEN);
        c.close();
    }
}
