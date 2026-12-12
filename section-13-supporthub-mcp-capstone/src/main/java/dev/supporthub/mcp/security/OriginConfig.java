package dev.supporthub.mcp.security;

import io.modelcontextprotocol.server.transport.DefaultServerTransportSecurityValidator;
import io.modelcontextprotocol.server.transport.ServerHttpHeaderValidator;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Browser clients: only these web origins may call the MCP endpoint. */
@Configuration
@ConditionalOnProperty("supporthub.allowed-origins")
class OriginConfig {

    @Bean
    ServerHttpHeaderValidator originValidator(
            @Value("${supporthub.allowed-origins}") List<String> origins) {
        return DefaultServerTransportSecurityValidator.builder()
                .allowedOrigins(origins)
                .build();
    }
}
