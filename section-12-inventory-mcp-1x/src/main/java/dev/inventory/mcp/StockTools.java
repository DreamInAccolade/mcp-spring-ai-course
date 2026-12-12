package dev.inventory.mcp;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.springaicommunity.mcp.annotation.McpResource;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class StockTools {

    public record Stock(String sku, String warehouse, int quantity) { }

    public static class UnknownSkuException extends Exception {
        public UnknownSkuException(String sku) {
            super("Unknown SKU " + sku);
        }
    }

    private final Map<String, Integer> lyon =
            Map.of("KB-100", 42, "MS-200", 0, "HD-300", 7);

    private final ObjectMapper json;

    public StockTools(ObjectMapper json) {
        this.json = json;
    }

    @McpTool(name = "get_stock",
            description = "Stock level of one product in Lyon")
    public Stock getStock(
            @McpToolParam(description = "Product SKU, e.g. KB-100")
            String sku) throws UnknownSkuException {
        Integer quantity = lyon.get(sku);
        if (quantity == null) {
            throw new UnknownSkuException(sku);
        }
        return new Stock(sku, "Lyon", quantity);
    }

    @McpResource(uri = "inventory://lyon/stock.json",
            name = "lyon-stock", description = "All stock in Lyon",
            mimeType = "application/json")
    public String lyonStock() throws Exception {
        return json.writeValueAsString(lyon);
    }
}
