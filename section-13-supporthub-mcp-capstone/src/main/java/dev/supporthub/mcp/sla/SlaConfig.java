package dev.supporthub.mcp.sla;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class SlaConfig {

    /** A bean, so a test can replace it with a fixed time. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
