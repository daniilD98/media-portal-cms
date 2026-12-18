package com.example.mediaportal.service;

import com.example.mediaportal.dto.ArticleRequest;
import com.example.mediaportal.dto.ArticleResponse;
import com.example.mediaportal.entity.Article;
import com.example.mediaportal.exception.ResourceNotFoundException;
import com.example.mediaportal.repository.ArticleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ArticleService {

    private static final String RESOURCE = "Article";

    private final ArticleRepository articleRepository;

    public ArticleService(ArticleRepository articleRepository) {
        this.articleRepository = articleRepository;
    }

    public List<ArticleResponse> findAll() {
        return articleRepository.findAll().stream().map(ArticleResponse::from).toList();
    }

    public ArticleResponse findById(Long id) {
        return ArticleResponse.from(getOrThrow(id));
    }

    @Transactional
    public ArticleResponse create(ArticleRequest request) {
        Article article = new Article(request.title(), request.text(), request.author(),
                request.publishedAt() != null ? request.publishedAt() : Instant.now());
        return ArticleResponse.from(articleRepository.save(article));
    }

    @Transactional
    public ArticleResponse update(Long id, ArticleRequest request) {
        Article article = getOrThrow(id);
        article.setTitle(request.title());
        article.setText(request.text());
        article.setAuthor(request.author());
        if (request.publishedAt() != null) {
            article.setPublishedAt(request.publishedAt());
        }
        return ArticleResponse.from(article);
    }

    @Transactional
    public void delete(Long id) {
        articleRepository.delete(getOrThrow(id));
    }

    private Article getOrThrow(Long id) {
        return articleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }
}
