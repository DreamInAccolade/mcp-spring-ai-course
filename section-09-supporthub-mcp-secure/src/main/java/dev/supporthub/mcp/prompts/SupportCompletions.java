package dev.supporthub.mcp.prompts;

import dev.supporthub.mcp.customer.CustomerService;
import dev.supporthub.mcp.customer.CustomerView;
import dev.supporthub.mcp.kb.KbArticle;
import dev.supporthub.mcp.kb.KbService;
import io.modelcontextprotocol.spec.McpSchema.CompleteRequest;
import java.util.List;
import org.springframework.ai.mcp.annotation.McpComplete;
import org.springframework.stereotype.Component;

@Component
public class SupportCompletions {

    private final CustomerService customers;
    private final KbService kb;

    public SupportCompletions(CustomerService customers, KbService kb) {
        this.customers = customers;
        this.kb = kb;
    }

    @McpComplete(prompt = "reply-to-customer")
    public List<String> completeCustomer(
            CompleteRequest.CompleteArgument argument) {
        if (!argument.name().equals("customer")) return List.of();
        String typed = argument.value().toLowerCase();
        return customers.listCustomers().stream()
                .map(CustomerView::name)
                .filter(n -> n.toLowerCase().startsWith(typed))
                .limit(10)
                .toList();
    }

    @McpComplete(uri = "kb://articles/{slug}")
    public List<String> completeSlug(
            CompleteRequest.CompleteArgument argument) {
        String typed = argument.value();
        return kb.all().stream()
                .map(KbArticle::getSlug)
                .filter(s -> s.startsWith(typed))
                .toList();
    }
}
