package dev.supporthub.copilot.security;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;

/**
 * The chat page stays open because the Copilot runs on your laptop.
 * Put a login in front of it before you deploy it anywhere.
 */
@Configuration
@ConditionalOnWebApplication
class WebSecurityConfig {

    @Bean
    SecurityFilterChain localChain(HttpSecurity http) {
        return http
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .csrf(AbstractHttpConfigurer::disable)
                .build();
    }
}
