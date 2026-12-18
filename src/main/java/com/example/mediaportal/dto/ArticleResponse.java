package com.example.mediaportal.dto;

import com.example.mediaportal.entity.Article;

import java.time.Instant;

public record ArticleResponse(Long id, String title, String text, String author, Instant publishedAt) {

    public static ArticleResponse from(Article article) {
        return new ArticleResponse(article.getId(), article.getTitle(), article.getText(),
                article.getAuthor(), article.getPublishedAt());
    }
}
