package dev.supporthub.copilot.security;

import io.modelcontextprotocol.modern.client.transport.McpHttpRequestCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("apikey")
class ApiKeyClientConfig {

    @Bean
    McpHttpRequestCustomizer apiKeyHeader(
            @Value("${supporthub.api-key}") String apiKey) {
        return McpHttpRequestCustomizer.fromSync(
                (request, headers, ctx) -> headers.set("X-API-key", apiKey));
    }
}
