package dev.supporthub.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import io.modelcontextprotocol.modern.McpSchema.CallToolResult;
import io.modelcontextprotocol.modern.McpSchema.TextContent;
import io.modelcontextprotocol.modern.client.McpClient;
import io.modelcontextprotocol.modern.client.McpSyncClient;
import io.modelcontextprotocol.modern.client.transport.HttpClientMcpTransport;
import io.modelcontextprotocol.modern.client.transport.McpHttpRequestCustomizer;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;

@ExtendWith(OutputCaptureExtension.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("oauth")
@Import({ TestcontainersConfig.class, OAuthSecurityTest.Keys.class })
class OAuthSecurityTest {

    static final KeyPair KEYS = newKeys();

    @TestConfiguration
    static class Keys {
        @Bean
        JwtDecoder testDecoder() {
            return NimbusJwtDecoder
                    .withPublicKey((RSAPublicKey) KEYS.getPublic()).build();
        }
    }

    @LocalServerPort int port;

    @Test
    void noTokenIsRejected() {
        assertThatThrownBy(() -> client(null).listTools().list())
                .hasMessageContaining("401");
    }

    @Test
    void tokenForAnotherServerIsRejected() {
        var stolen = token("https://other.example/mcp", "tickets.read");
        assertThatThrownBy(() -> client(stolen).listTools().list())
                .hasMessageContaining("401");
    }

    @Test
    void readScopeCanSearch() {
        var r = call(token(resource(), "tickets.read"), "search_tickets",
                Map.of("status", "OPEN"));
        assertThat(r.isError()).isFalse();
    }

    @Test
    void readScopeCannotWrite() {
        var r = call(token(resource(), "tickets.read"), "assign_ticket",
                Map.of("id", 1, "agent", "sam"));
        assertThat(r.isError()).isTrue();
        assertThat(((TextContent) r.content().getFirst()).text())
                .contains("Access Denied");
    }

    @Test
    void deniedCallIsAudited(CapturedOutput output) {
        call(token(resource(), "tickets.read"), "add_comment",
                Map.of("id", 1, "author", "sam", "body", "hello"));
        assertThat(output).contains(
                "tool=add_comment caller=test-client outcome=denied");
    }

    @Test
    void writeScopeCanAssign() {
        var r = call(token(resource(), "tickets.read", "tickets.write"),
                "assign_ticket", Map.of("id", 1, "agent", "sam"));
        assertThat(r.isError()).isFalse();
    }

    String resource() {
        return "http://localhost:" + port + "/mcp";
    }

    CallToolResult call(String token, String tool, Map<String, Object> args) {
        return client(token).tool(tool).arguments(args).call();
    }

    McpSyncClient client(String token) {
        var transport = HttpClientMcpTransport.builder(resource());
        if (token != null) {
            transport.requestCustomizer(McpHttpRequestCustomizer.fromSync(
                    (request, headers, ctx) ->
                            headers.set("Authorization", "Bearer " + token)));
        }
        return McpClient.sync(transport.build()).build();
    }

    static String token(String audience, String... scopes) {
        var jwk = new RSAKey.Builder((RSAPublicKey) KEYS.getPublic())
                .privateKey((RSAPrivateKey) KEYS.getPrivate()).build();
        var encoder = new NimbusJwtEncoder(
                new ImmutableJWKSet<>(new JWKSet(jwk)));
        var now = Instant.now();
        var claims = JwtClaimsSet.builder()
                .issuer("http://localhost:9000")
                .subject("test-client")
                .audience(List.of(audience))
                .issuedAt(now).expiresAt(now.plusSeconds(300))
                .claim("scope", List.of(scopes))
                .build();
        return encoder.encode(JwtEncoderParameters.from(claims))
                .getTokenValue();
    }

    static KeyPair newKeys() {
        try {
            var generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        }
        catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
