package dev.inventory.mcp;

import java.util.List;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

@Component
public class WarehouseTools {

    @Tool(name = "list_warehouses",
            description = "List the warehouses we ship from")
    public List<String> listWarehouses() {
        return List.of("Lyon", "Rotterdam", "Porto");
    }

    @Tool(name = "warehouse_address",
            description = "Postal address of one warehouse")
    public String address(
            @ToolParam(description = "Warehouse name") String name) {
        return switch (name) {
            case "Lyon" -> "12 quai Perrache, Lyon";
            case "Rotterdam" -> "Maashaven 4, Rotterdam";
            case "Porto" -> "Rua do Ouro 80, Porto";
            default -> throw new IllegalArgumentException(
                    "Unknown warehouse " + name);
        };
    }
}
