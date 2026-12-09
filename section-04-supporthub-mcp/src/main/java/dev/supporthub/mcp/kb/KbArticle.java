package dev.supporthub.mcp.kb;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;

@Entity
public class KbArticle {

    @Id
    private String slug;
    private String title;
    private String body;
    private Instant updatedAt;

    protected KbArticle() { }

    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public Instant getUpdatedAt() { return updatedAt; }
}
