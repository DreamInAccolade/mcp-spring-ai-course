package dev.supporthub.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.*;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.zip.GZIPInputStream;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfig.class)
class McpContextTest {

    @LocalServerPort int port;
    McpSyncClient client;
    List<List<Tool>> toolChanges = new CopyOnWriteArrayList<>();

    @BeforeEach
    void connect() {
        client = McpClient.sync(HttpClientStreamableHttpTransport
                        .builder("http://localhost:" + port).build())
                .toolsChangeConsumer(toolChanges::add).build();
        client.initialize();
    }

    @AfterEach
    void close() { client.close(); }

    @Test
    void listsResourcesAndTemplates() {
        assertThat(client.listResources().resources())
                .extracting(Resource::uri).containsExactlyInAnyOrder(
                        "kb://articles", "reports://weekly.csv",
                        "reports://weekly.csv.gz");
        assertThat(client.listResourceTemplates().resourceTemplates())
                .extracting(ResourceTemplate::uriTemplate)
                .containsExactlyInAnyOrder("kb://articles/{slug}",
                        "ticket://{id}");
    }

    @Test
    void readsTemplates() {
        assertThat(text("kb://articles/webhooks-401"))
                .startsWith("# Fixing webhook 401 errors");
        assertThat(text("ticket://2")).contains("\"assignee\":\"sam\"");
    }

    @Test
    void unknownResourceIsAProtocolError() {
        assertThatThrownBy(() -> text("kb://articles/nope"))
                .hasMessageContaining("No article: nope");
    }

    @Test
    void gzipBlobDecodes() throws Exception {
        var r = client.readResource(
                new ReadResourceRequest("reports://weekly.csv.gz"));
        var blob = (BlobResourceContents) r.contents().getFirst();
        byte[] gz = Base64.getDecoder().decode(blob.blob());
        try (var in = new GZIPInputStream(new ByteArrayInputStream(gz))) {
            String csv = new String(in.readAllBytes(),
                    StandardCharsets.UTF_8);
            assertThat(csv).startsWith("id,customer,subject");
        }
    }

    @Test
    void weeklySummaryEmbedsTheReport() {
        var p = client.getPrompt(
                new GetPromptRequest("weekly-summary", Map.of()));
        var first = (EmbeddedResource) p.messages().getFirst().content();
        assertThat(first.resource().uri()).isEqualTo("reports://weekly.csv");
    }

    @Test
    void triageRejectsBadId() {
        assertThatThrownBy(() -> client.getPrompt(new GetPromptRequest(
                "triage-ticket", Map.of("ticketId", "abc"))))
                .hasMessageContaining("ticketId must be a number");
    }

    @Test
    void completesCustomersAndSlugs() {
        var customers = client.completeCompletion(new CompleteRequest(
                new PromptReference("reply-to-customer"),
                new CompleteRequest.CompleteArgument("customer", "n")));
        assertThat(customers.completion().values())
                .containsExactly("Nova Logistics");
        var slugs = client.completeCompletion(new CompleteRequest(
                new ResourceReference("kb://articles/{slug}"),
                new CompleteRequest.CompleteArgument("slug", "re")));
        assertThat(slugs.completion().values())
                .containsExactly("reset-password");
    }

    @Test
    void incidentModeAddsAndRemovesATool() throws Exception {
        admin("POST");
        await(() -> names().contains("announce_outage"));
        var r = client.callTool(new CallToolRequest("announce_outage",
                Map.of("message", "Login service degraded")));
        assertThat(r.isError()).isFalse();
        admin("DELETE");
        await(() -> !names().contains("announce_outage"));
        assertThat(toolChanges).isNotEmpty();
    }

    List<String> names() {
        return client.listTools().tools().stream().map(Tool::name).toList();
    }

    void admin(String method) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(
                        "http://localhost:" + port + "/admin/incident"))
                .method(method, HttpRequest.BodyPublishers.noBody()).build();
        var res = HttpClient.newHttpClient()
                .send(req, HttpResponse.BodyHandlers.discarding());
        assertThat(res.statusCode()).isEqualTo(204);
    }

    void await(java.util.function.BooleanSupplier ok) throws Exception {
        for (int i = 0; i < 50 && !ok.getAsBoolean(); i++) Thread.sleep(100);
        assertThat(ok.getAsBoolean()).isTrue();
    }

    String text(String uri) {
        var r = client.readResource(new ReadResourceRequest(uri));
        return ((TextResourceContents) r.contents().getFirst()).text();
    }
}
