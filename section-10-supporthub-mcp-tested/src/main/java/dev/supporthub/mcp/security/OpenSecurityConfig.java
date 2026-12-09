package dev.supporthub.mcp.security;

import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/** Local development only: no profile, no authentication. */
@Configuration
@Profile("!apikey & !oauth")
class OpenSecurityConfig {

    @Bean
    SecurityFilterChain openChain(HttpSecurity http) {
        LoggerFactory.getLogger(OpenSecurityConfig.class).warn(
                "SupportHub runs WITHOUT authentication. "
                + "Use the apikey or oauth profile outside your laptop.");
        return http
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .csrf(AbstractHttpConfigurer::disable)
                .build();
    }
}
