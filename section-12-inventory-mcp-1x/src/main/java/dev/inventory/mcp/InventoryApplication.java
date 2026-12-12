package dev.inventory.mcp;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class InventoryApplication {

    public static void main(String[] args) {
        SpringApplication.run(InventoryApplication.class, args);
    }

    // Spring AI 1.0 style: @Tool methods exposed through a provider
    @Bean
    ToolCallbackProvider warehouseToolProvider(WarehouseTools tools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(tools).build();
    }
}
