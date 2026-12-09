package dev.supporthub.hello;

import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

@Component
public class GreetingTools {

    @McpTool(name = "greet",
             description = "Greets a person by first name",
             annotations = @McpTool.McpAnnotations(
                     readOnlyHint = true, destructiveHint = false))
    public String greet(
            @McpToolParam(description = "The person's first name")
            String name) {
        return "Hello " + name + ", welcome to SupportHub!";
    }
}
