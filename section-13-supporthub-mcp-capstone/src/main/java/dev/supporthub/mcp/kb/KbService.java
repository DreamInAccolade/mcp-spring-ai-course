package dev.supporthub.mcp.kb;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class KbService {

    private final KbArticleRepository articles;

    public KbService(KbArticleRepository articles) {
        this.articles = articles;
    }

    public List<KbArticle> all() {
        return articles.findAll(Sort.by("slug"));
    }

    public Optional<KbArticle> bySlug(String slug) {
        return articles.findById(slug);
    }
}
