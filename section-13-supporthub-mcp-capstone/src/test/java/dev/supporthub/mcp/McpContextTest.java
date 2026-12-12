package dev.supporthub.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.modelcontextprotocol.modern.McpException;
import io.modelcontextprotocol.modern.McpSchema.*;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.SubscriptionEvent;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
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
    List<SubscriptionEvent> toolChanges = new CopyOnWriteArrayList<>();

    @BeforeEach
    void connect() {
        client = McpClient.sync(HttpClientMcpTransport
                        .builder("http://localhost:" + port + "/mcp").build())
                .build();
    }

    @Test
    void listsResourcesAndTemplates() {
        assertThat(client.resources().list().resources())
                .extracting(Resource::uri).containsExactlyInAnyOrder(
                        "kb://articles", "reports://weekly.csv",
                        "reports://weekly.csv.gz", "sla://policy");
        assertThat(client.resourceTemplates().list().resourceTemplates())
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
                .isInstanceOfSatisfying(McpException.class, e -> assertThat(
                        e.error().code()).isEqualTo(-32602))
                .hasMessageContaining("No article: nope");
        assertThatThrownBy(() -> text("ticket://abc"))
                .hasMessageContaining("must be a number");
    }

    @Test
    void gzipBlobDecodes() throws Exception {
        var r = client.resource("reports://weekly.csv.gz").read();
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
        var p = client.prompt("weekly-summary").get();
        var first = (EmbeddedResource) p.messages().getFirst().content();
        assertThat(first.resource().uri()).isEqualTo("reports://weekly.csv");
    }

    @Test
    void triageRejectsBadId() {
        assertThatThrownBy(() -> client.prompt("triage-ticket")
                .arguments(Map.of("ticketId", "abc")).get())
                .hasMessageContaining("ticketId must be a number");
    }

    @Test
    void completesCustomersAndSlugs() {
        var customers = client.completion(
                new PromptReference("reply-to-customer"), "customer", "n")
                .complete();
        assertThat(customers.completion().values())
                .containsExactly("Nova Logistics");
        var slugs = client.completion(
                new ResourceReference("kb://articles/{slug}"), "slug", "re")
                .complete();
        assertThat(slugs.completion().values())
                .containsExactly("reset-password");
    }

    @Test
    void incidentModeAddsAndRemovesATool() throws Exception {
        try (var listening = client.listen().toolsChanged()
                .open(toolChanges::add)) {
        admin("POST");
        await(() -> names().contains("announce_outage"));
        var r = client.tool("announce_outage")
                .arguments(Map.of("message", "Login service degraded")).call();
        assertThat(r.isError()).isFalse();
        admin("DELETE");
        await(() -> !names().contains("announce_outage"));
        await(() -> toolChanges.stream().anyMatch(
                e -> e instanceof SubscriptionEvent.ToolsListChanged));
        }
    }

    List<String> names() {
        return client.listTools().skipCache().list().tools().stream()
                .map(Tool::name).toList();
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
        var r = client.resource(uri).read();
        return ((TextResourceContents) r.contents().getFirst()).text();
    }
}
