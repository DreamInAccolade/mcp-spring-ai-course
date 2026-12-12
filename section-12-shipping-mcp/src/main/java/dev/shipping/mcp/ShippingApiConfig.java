package dev.shipping.mcp;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
class ShippingApiConfig {

    @Bean
    ShippingApi shippingApi(RestClient.Builder builder,
            @Value("${shipping.api.base-url}") String baseUrl,
            @Value("${shipping.api.key:}") String key,
            @Value("${shipping.api.connect-timeout}") Duration connect,
            @Value("${shipping.api.read-timeout}") Duration read) {
        var factory = new JdkClientHttpRequestFactory(HttpClient
                .newBuilder().connectTimeout(connect).build());
        factory.setReadTimeout(read);
        return new ShippingApi(builder.requestFactory(factory),
                baseUrl, key);
    }
}
