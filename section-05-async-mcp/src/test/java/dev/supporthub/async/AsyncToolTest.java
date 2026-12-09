package dev.supporthub.async;

import static org.assertj.core.api.Assertions.assertThat;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AsyncToolTest {
    @LocalServerPort int port;

    @Test
    void monoTool() {
        var c = McpClient.sync(HttpClientStreamableHttpTransport
                .builder("http://localhost:" + port).build()).build();
        c.initialize();
        System.out.println("TOOLS " + c.listTools().tools().stream().map(Tool::name).toList());
        var r = c.callTool(new CallToolRequest("service_status", Map.of("service", "billing")));
        System.out.println("RESULT " + r);
        assertThat(((TextContent) r.content().getFirst()).text()).isEqualTo("billing is operational");
        c.close();
    }
}
