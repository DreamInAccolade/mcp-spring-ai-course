package dev.supporthub.mcp.security;

import static org.springaicommunity.mcp.security.server.config.McpApiKeyConfigurer.mcpServerApiKey;

import java.util.List;

import org.springaicommunity.mcp.security.server.apikey.ApiKeyEntityRepository;
import org.springaicommunity.mcp.security.server.apikey.memory.ApiKeyEntityImpl;
import org.springaicommunity.mcp.security.server.apikey.memory.InMemoryApiKeyEntityRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Profile("apikey")
class ApiKeySecurityConfig {

    @Bean
    ApiKeyEntityRepository<ApiKeyEntityImpl> apiKeys(
            @Value("${supporthub.api-key.id}") String id,
            @Value("${supporthub.api-key.secret}") String secret) {
        var key = ApiKeyEntityImpl.builder()
                .id(id)
                .secret(secret)
                .name("Support Copilot")
                .build();
        return new InMemoryApiKeyEntityRepository<>(List.of(key));
    }

    @Bean
    SecurityFilterChain apiKeyChain(HttpSecurity http,
            ApiKeyEntityRepository<ApiKeyEntityImpl> apiKeys) {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/mcp").authenticated()
                        .requestMatchers(EndpointRequest.toAnyEndpoint())
                        .permitAll()
                        .anyRequest().denyAll())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS))
                .with(mcpServerApiKey(),
                        apiKey -> apiKey.apiKeyRepository(apiKeys))
                .build();
    }
}
