package dev.supporthub.mcp.security;

import static org.springaicommunity.mcp.security.server.config.McpServerOAuth2Configurer.mcpServerOAuth2;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@Profile("oauth")
@EnableMethodSecurity
class OAuthSecurityConfig {

    @Bean
    SecurityFilterChain oauthChain(HttpSecurity http,
            @Value("${supporthub.issuer-uri}") String issuer,
            ObjectProvider<JwtDecoder> customDecoder) {
        return http
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/mcp").authenticated()
                        .requestMatchers(EndpointRequest.toAnyEndpoint())
                        .permitAll()
                        .anyRequest().denyAll())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS))
                .with(mcpServerOAuth2(), mcp -> {
                    mcp.authorizationServer(issuer);
                    mcp.validateAudienceClaim(true);
                    customDecoder.ifAvailable(mcp::jwtDecoder);
                })
                .build();
    }
}
