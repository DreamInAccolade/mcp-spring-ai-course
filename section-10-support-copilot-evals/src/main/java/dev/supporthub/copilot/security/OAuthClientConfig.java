package dev.supporthub.copilot.security;

import io.modelcontextprotocol.modern.client.transport.McpHttpRequestCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.endpoint.RestClientClientCredentialsTokenResponseClient;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.util.LinkedMultiValueMap;

@Configuration
@Profile("oauth")
class OAuthClientConfig {

    static final String REGISTRATION = "supporthub";

    @Bean
    OAuth2AuthorizedClientManager supportHubTokens(
            ClientRegistrationRepository registrations,
            OAuth2AuthorizedClientService clients) {
        var tokenClient = new RestClientClientCredentialsTokenResponseClient();
        tokenClient.addParametersConverter(grant -> {
            var extra = new LinkedMultiValueMap<String, String>();
            // RFC 8707: say which server this token is for
            extra.add("resource", "http://localhost:8080/mcp");
            return extra;
        });
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                registrations, clients);
        manager.setAuthorizedClientProvider(
                OAuth2AuthorizedClientProviderBuilder.builder()
                        .clientCredentials(c ->
                                c.accessTokenResponseClient(tokenClient))
                        .build());
        return manager;
    }

    @Bean
    McpHttpRequestCustomizer bearerToken(OAuth2AuthorizedClientManager tokens) {
        return McpHttpRequestCustomizer.fromSync((request, headers, ctx) -> {
            var authorized = tokens.authorize(OAuth2AuthorizeRequest
                    .withClientRegistrationId(REGISTRATION)
                    .principal("support-copilot")
                    .build());
            headers.set("Authorization",
                    "Bearer " + authorized.getAccessToken().getTokenValue());
        });
    }
}
