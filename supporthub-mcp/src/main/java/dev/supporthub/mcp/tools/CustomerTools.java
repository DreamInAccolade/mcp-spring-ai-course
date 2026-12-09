package dev.supporthub.mcp.tools;

import dev.supporthub.mcp.customer.CustomerService;
import dev.supporthub.mcp.customer.CustomerView;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpTool.McpAnnotations;
import org.springframework.stereotype.Component;

@Component
public class CustomerTools {

    private final CustomerService customers;

    public CustomerTools(CustomerService customers) {
        this.customers = customers;
    }

    @McpTool(name = "list_customers",
            description = """
                    List all customers with their plan (FREE, PRO, \
                    ENTERPRISE), sorted by name.""",
            annotations = @McpAnnotations(readOnlyHint = true,
                    destructiveHint = false, openWorldHint = false))
    public List<CustomerView> listCustomers() {
        return customers.listCustomers();
    }
}
