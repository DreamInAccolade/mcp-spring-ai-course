package dev.supporthub.mcp.kb;

import org.springframework.data.jpa.repository.JpaRepository;

public interface KbArticleRepository
        extends JpaRepository<KbArticle, String> {
}
