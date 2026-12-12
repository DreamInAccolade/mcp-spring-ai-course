package dev.supporthub.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import dev.supporthub.mcp.ticket.NewTicket;
import dev.supporthub.mcp.ticket.Priority;
import dev.supporthub.mcp.ticket.TicketService;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.McpSchema.TextContent;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import io.modelcontextprotocol.modern.client.transport.McpHttpRequestCustomizer;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/** extend_sla needs its own scope: sla.write. */
@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("oauth")
@Import({ TestcontainersConfig.class, OAuthSecurityTest.Keys.class })
class SlaSecurityTest {

    @LocalServerPort int port;
    @Autowired TicketService tickets;

    @Test
    void readScopeCanSeeSlaStatus() {
        var r = call("get_sla_status", Map.of("ticketId", 4),
                "tickets.read");
        assertThat(r.isError()).isFalse();
    }

    @Test
    void ticketWriteScopeIsNotEnoughToExtend(CapturedOutput output) {
        var r = call("extend_sla", Map.of("ticketId", 4, "hours", 2,
                "reason", "More time"), "tickets.read", "tickets.write");

        assertThat(r.isError()).isTrue();
        assertThat(text(r)).contains("Access Denied");
        assertThat(output).contains(
                "tool=extend_sla caller=test-client outcome=denied");
    }

    @Test
    void slaWriteScopeCanExtend(CapturedOutput output) {
        long id = tickets.create(new NewTicket("Pixel Garden",
                "SLA security test", "Created by SlaSecurityTest.",
                Priority.HIGH)).id();

        var r = call("extend_sla", Map.of("ticketId", id, "hours", 2,
                "reason", "Customer agreed"), "tickets.read", "sla.write");

        assertThat(r.isError()).isFalse();
        assertThat(output).contains(
                "tool=extend_sla caller=test-client outcome=ok");
    }

    CallToolResult call(String tool, Map<String, Object> args,
                        String... scopes) {
        String resource = "http://localhost:" + port + "/mcp";
        String token = OAuthSecurityTest.token(resource, scopes);
        var transport = HttpClientMcpTransport.builder(resource)
                .requestCustomizer(McpHttpRequestCustomizer.fromSync(
                        (request, headers, ctx) -> headers.set(
                                "Authorization", "Bearer " + token)))
                .build();
        return McpClient.sync(transport).build()
                .tool(tool).arguments(args).call();
    }

    static String text(CallToolResult r) {
        return ((TextContent) r.content().getFirst()).text();
    }
}
