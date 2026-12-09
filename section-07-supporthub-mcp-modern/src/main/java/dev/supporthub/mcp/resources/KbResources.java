package dev.supporthub.mcp.resources;

import dev.supporthub.mcp.kb.KbArticle;
import dev.supporthub.mcp.kb.KbService;
import java.util.stream.Collectors;
import io.modelcontextprotocol.modern.McpException;
import org.springframework.ai.mcp.annotation.McpResource;
import org.springframework.stereotype.Component;

@Component
public class KbResources {

    private final KbService kb;

    public KbResources(KbService kb) {
        this.kb = kb;
    }

    @McpResource(uri = "kb://articles", name = "kb-index",
            description = "All knowledge base articles: slug and title",
            mimeType = "text/markdown")
    public String index() {
        return kb.all().stream()
                .map(a -> "- kb://articles/" + a.getSlug()
                        + " : " + a.getTitle())
                .collect(Collectors.joining("\n",
                        "# SupportHub knowledge base\n\n", "\n"));
    }

    @McpResource(uri = "kb://articles/{slug}", name = "kb-article",
            description = "One how-to article, in Markdown",
            mimeType = "text/markdown")
    public String article(String slug) {
        KbArticle a = kb.bySlug(slug).orElseThrow(() ->
                McpException.invalidParams("No article: " + slug));
        return "# " + a.getTitle() + "\n\n" + a.getBody() + "\n";
    }
}
