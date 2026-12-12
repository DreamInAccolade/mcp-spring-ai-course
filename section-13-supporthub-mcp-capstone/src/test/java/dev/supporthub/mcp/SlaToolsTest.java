package dev.supporthub.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import dev.supporthub.mcp.ticket.NewTicket;
import dev.supporthub.mcp.ticket.Priority;
import dev.supporthub.mcp.ticket.TicketService;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.McpSchema.TextContent;
import io.modelcontextprotocol.modern.McpSchema.TextResourceContents;
import io.modelcontextprotocol.modern.McpSchema.Tool;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

/** The SLA module seen from a real MCP client. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfig.class)
class SlaToolsTest {

    @LocalServerPort int port;
    @Autowired TicketService tickets;
    McpSyncClient client;

    @BeforeEach
    void connect() {
        var transport = HttpClientMcpTransport
                .builder("http://localhost:" + port + "/mcp").build();
        client = McpClient.sync(transport).build();
    }

    @Test
    void readToolsSayTheyAreReadOnly() {
        assertThat(tool("get_sla_status").annotations().readOnlyHint())
                .isTrue();
        assertThat(tool("get_sla_status").outputSchema()).isNotNull();
        assertThat(tool("list_sla_at_risk").annotations().readOnlyHint())
                .isTrue();
        assertThat(tool("extend_sla").annotations().readOnlyHint())
                .isFalse();
    }

    @Test
    void seedTicketFourIsBreached() {
        var r = call("get_sla_status", Map.of("ticketId", 4));
        assertThat(r.isError()).isFalse();
        assertThat(text(r)).contains("\"state\":\"BREACHED\"")
                .contains("\"targetHours\":4");
    }

    @Test
    void atRiskListAnswers() {
        var r = call("list_sla_at_risk", Map.of("limit", 5));
        assertThat(r.isError()).isFalse();
    }

    @Test
    void unknownTicketIsAToolError() {
        var r = call("get_sla_status", Map.of("ticketId", 9999));
        assertThat(r.isError()).isTrue();
        assertThat(text(r)).contains("Ticket 9999 not found");
    }

    @Test
    void extendAddsHours() {
        long id = tickets.create(new NewTicket("Pixel Garden",
                "SLA tool test", "Created by SlaToolsTest.",
                Priority.HIGH)).id();

        var r = call("extend_sla", Map.of("ticketId", id, "hours", 6,
                "reason", "Customer asked us to wait for their release"));

        assertThat(r.isError()).isFalse();
        assertThat(text(r)).contains("\"extraHours\":6");
    }

    @Test
    void tooManyHoursIsAToolErrorTheModelCanFix() {
        var r = call("extend_sla", Map.of("ticketId", 1, "hours", 500,
                "reason", "More time"));
        assertThat(r.isError()).isTrue();
        assertThat(text(r)).contains("between 1 and 72");
    }

    @Test
    void policyResourceIsATable() {
        var contents = client.resource("sla://policy").read().contents();
        var md = ((TextResourceContents) contents.getFirst()).text();
        assertThat(md).contains("| ENTERPRISE | URGENT | 2 |")
                .contains("| FREE | LOW | 240 |");
    }

    Tool tool(String name) {
        return client.listTools().list().tools().stream()
                .filter(t -> t.name().equals(name)).findFirst().orElseThrow();
    }

    CallToolResult call(String tool, Map<String, Object> args) {
        return client.tool(tool).arguments(args).call();
    }

    static String text(CallToolResult r) {
        return ((TextContent) r.content().getFirst()).text();
    }
}
