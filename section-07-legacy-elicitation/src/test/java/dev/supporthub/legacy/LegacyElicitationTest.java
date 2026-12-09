package dev.supporthub.legacy;

import static org.assertj.core.api.Assertions.assertThat;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.*;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LegacyElicitationTest {

    @LocalServerPort int port;
    @Autowired LegacyCloseTools tools;

    @Test
    void asksTheUserMidCall() {
        List<ElicitRequest> asked = new CopyOnWriteArrayList<>();
        var client = McpClient.sync(HttpClientStreamableHttpTransport
                        .builder("http://localhost:" + port).build())
                .capabilities(ClientCapabilities.builder().elicitation().build())
                .elicitation(req -> {
                    asked.add(req);
                    return new ElicitResult(ElicitResult.Action.ACCEPT,
                            Map.of("confirm", true, "note", "fixed"));
                })
                .build();
        client.initialize();
        var r = client.callTool(new CallToolRequest("close_ticket", Map.of("ticketId", 4)));
        System.out.println("ASKED " + asked);
        assertThat(((TextContent) r.content().getFirst()).text()).isEqualTo("Ticket #4 closed.");
        assertThat(tools.status.get(4L)).isEqualTo("CLOSED");
        client.close();
    }

    @Test
    void clientWithoutElicitation() {
        var client = McpClient.sync(HttpClientStreamableHttpTransport
                .builder("http://localhost:" + port).build()).build();
        client.initialize();
        var r = client.callTool(new CallToolRequest("close_ticket", Map.of("ticketId", 5)));
        assertThat(((TextContent) r.content().getFirst()).text()).contains("can't ask");
        client.close();
    }
}
