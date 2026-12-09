package dev.supporthub.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.modelcontextprotocol.modern.McpSchema.Tool;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import io.modelcontextprotocol.modern.client.transport.McpHttpRequestCustomizer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = { "supporthub.api-key.id=copilot",
                "supporthub.api-key.secret=test-secret" })
@ActiveProfiles("apikey")
@Import(TestcontainersConfig.class)
class ApiKeySecurityTest {

    @LocalServerPort int port;

    @Test
    void noKeyIsRejected() {
        assertThatThrownBy(() -> client(null).listTools().list())
                .hasMessageContaining("401");
    }

    @Test
    void wrongSecretIsRejected() {
        assertThatThrownBy(() -> client("copilot.nope").listTools().list())
                .hasMessageContaining("401");
    }

    @Test
    void goodKeyListsTools() {
        var names = client("copilot.test-secret").listTools().list()
                .tools().stream().map(Tool::name).toList();
        assertThat(names).contains("search_tickets", "close_ticket");
    }

    McpSyncClient client(String apiKey) {
        var transport = HttpClientMcpTransport
                .builder("http://localhost:" + port + "/mcp");
        if (apiKey != null) {
            transport.requestCustomizer(McpHttpRequestCustomizer.fromSync(
                    (request, headers, ctx) ->
                            headers.set("X-API-key", apiKey)));
        }
        return McpClient.sync(transport.build()).build();
    }
}
