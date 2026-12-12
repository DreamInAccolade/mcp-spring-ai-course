package dev.supporthub.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import io.modelcontextprotocol.modern.McpSchema.*;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.SubscriptionEvent;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfig.class)
class McpToolsTest {

    @LocalServerPort int port;
    McpSyncClient client;
    List<ProgressParams> progress = new CopyOnWriteArrayList<>();

    @BeforeEach
    void connect() {
        var transport = HttpClientMcpTransport
                .builder("http://localhost:" + port + "/mcp").build();
        client = McpClient.sync(transport).build();
    }

    @Test
    void listsAllTools() {
        var names = client.listTools().list().tools().stream()
                .map(Tool::name).toList();
        assertThat(names).containsExactlyInAnyOrder("search_tickets",
                "get_ticket", "list_customers", "create_ticket",
                "assign_ticket", "add_comment", "bulk_reassign",
                "close_ticket", "reopen_ticket",
                "get_sla_status", "list_sla_at_risk", "extend_sla");
    }

    @Test
    void readOnlyToolsSayIt() {
        var search = tool("search_tickets");
        assertThat(search.annotations().readOnlyHint()).isTrue();
        assertThat((List<?>) search.inputSchema().get("required")).isEmpty();
        assertThat(tool("get_ticket").outputSchema()).isNotNull();
    }

    @Test
    void searchWithoutText() {
        var r = call("search_tickets", Map.of("status", "OPEN"));
        assertThat(r.isError()).isFalse();
    }

    @Test
    void structuredOutputAllowsNoAssignee() {
        var r = call("get_ticket", Map.of("id", 1));
        assertThat(r.isError()).isFalse();
    }

    @Test
    void unknownTicketIsAToolError() {
        var r = call("get_ticket", Map.of("id", 9999));
        assertThat(r.isError()).isTrue();
        assertThat(text(r)).contains("Ticket 9999 not found");
    }

    @Test
    void blankSubjectIsRejected() {
        var r = call("create_ticket", Map.of("customer", "Pixel Garden",
                "subject", " ", "description", "Broken"));
        assertThat(r.isError()).isTrue();
        assertThat(text(r)).contains("must not be blank");
    }

    @Test
    void bulkReassignReportsProgress() {
        var r = client.tool("bulk_reassign")
                .arguments(Map.of("from", "lee", "to", "kim"))
                .progress(progress::add).call();
        assertThat(r.isError()).isFalse();
        assertThat(progress).isNotEmpty();
    }

    Tool tool(String name) {
        return client.listTools().list().tools().stream()
                .filter(t -> t.name().equals(name)).findFirst().orElseThrow();
    }

    CallToolResult call(String name, Map<String, Object> args) {
        return client.tool(name).arguments(args).call();
    }

    String text(CallToolResult r) {
        return ((TextContent) r.content().getFirst()).text();
    }
}
