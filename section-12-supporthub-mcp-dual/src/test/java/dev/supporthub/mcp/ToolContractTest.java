package dev.supporthub.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import io.modelcontextprotocol.modern.McpSchema.Tool;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * The tool list is our public API: names, descriptions and schemas.
 * This test fails when it changes, so a change is always a decision.
 * To accept a change: ./mvnw test -Dcontract.update=true
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfig.class)
class ToolContractTest {

    static final Path SNAPSHOT =
            Path.of("src/test/resources/contract/tools.json");

    static final JsonMapper JSON = JsonMapper.builder()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
            .build();

    @LocalServerPort int port;

    @Test
    void toolListMatchesTheSnapshot() throws Exception {
        String actual = JSON.writeValueAsString(currentContract());

        if (Boolean.getBoolean("contract.update")) {
            Files.createDirectories(SNAPSHOT.getParent());
            Files.writeString(SNAPSHOT, actual);
        }

        assertThat(actual)
                .as("Tool contract changed. Review the diff, then run "
                        + "with -Dcontract.update=true to accept it.")
                .isEqualToNormalizingNewlines(Files.readString(SNAPSHOT));
    }

    @Test
    void everyToolExplainsItself() {
        for (Tool tool : tools()) {
            assertThat(tool.description())
                    .as("description of " + tool.name())
                    .hasSizeBetween(30, 400);
            assertThat(tool.annotations())
                    .as("annotations of " + tool.name()).isNotNull();
        }
    }

    List<Map<String, Object>> currentContract() {
        return tools().stream()
                .sorted(Comparator.comparing(Tool::name))
                .map(tool -> {
                    Map<String, Object> entry = new TreeMap<>();
                    entry.put("name", tool.name());
                    entry.put("description", tool.description());
                    entry.put("inputSchema", tool.inputSchema());
                    entry.put("readOnly",
                            tool.annotations().readOnlyHint());
                    entry.put("destructive",
                            tool.annotations().destructiveHint());
                    return entry;
                })
                .toList();
    }

    List<Tool> tools() {
        var transport = HttpClientMcpTransport
                .builder("http://localhost:" + port + "/mcp").build();
        return McpClient.sync(transport).build().listTools().list().tools();
    }
}
