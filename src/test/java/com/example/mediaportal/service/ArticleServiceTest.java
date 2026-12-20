package com.example.mediaportal.service;

import com.example.mediaportal.dto.ArticleRequest;
import com.example.mediaportal.dto.ArticleResponse;
import com.example.mediaportal.entity.Article;
import com.example.mediaportal.exception.ResourceNotFoundException;
import com.example.mediaportal.repository.ArticleRepository;
import com.example.mediaportal.statistics.ContentType;
import com.example.mediaportal.statistics.PopularContentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {

    private static final Instant PUBLISHED_AT = Instant.parse("2026-12-01T10:00:00Z");

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private PopularContentService popularContentService;

    @InjectMocks
    private ArticleService articleService;

    @Test
    void findAllReturnsAllArticles() {
        when(articleRepository.findAll()).thenReturn(List.of(article(1L, "First"), article(2L, "Second")));

        List<ArticleResponse> result = articleService.findAll();

        assertThat(result).extracting(ArticleResponse::title).containsExactly("First", "Second");
    }

    @Test
    void findByIdReturnsArticle() {
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article(1L, "Rise of Rome")));

        ArticleResponse result = articleService.findById(1L);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.title()).isEqualTo("Rise of Rome");
        assertThat(result.author()).isEqualTo("Author");
        assertThat(result.publishedAt()).isEqualTo(PUBLISHED_AT);
    }

    @Test
    void findByIdThrowsWhenArticleIsMissing() {
        when(articleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Article with id 99 not found");
    }

    @Test
    void createKeepsProvidedPublicationDate() {
        when(articleRepository.save(any(Article.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ArticleResponse result = articleService.create(
                new ArticleRequest("Title", "Text", "Author", PUBLISHED_AT));

        assertThat(result.title()).isEqualTo("Title");
        assertThat(result.text()).isEqualTo("Text");
        assertThat(result.publishedAt()).isEqualTo(PUBLISHED_AT);
    }

    @Test
    void createUsesCurrentTimeWhenPublicationDateIsMissing() {
        when(articleRepository.save(any(Article.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Instant before = Instant.now();

        ArticleResponse result = articleService.create(new ArticleRequest("Title", "Text", "Author", null));

        assertThat(result.publishedAt()).isBetween(before, Instant.now());
    }

    @Test
    void updateChangesFieldsAndKeepsDateWhenNotProvided() {
        Article article = article(1L, "Old title");
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));

        ArticleResponse result = articleService.update(1L,
                new ArticleRequest("New title", "New text", "New author", null));

        assertThat(result.title()).isEqualTo("New title");
        assertThat(result.text()).isEqualTo("New text");
        assertThat(result.author()).isEqualTo("New author");
        assertThat(result.publishedAt()).isEqualTo(PUBLISHED_AT);
        assertThat(article.getTitle()).isEqualTo("New title");
    }

    @Test
    void updateThrowsWhenArticleIsMissing() {
        when(articleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.update(99L,
                new ArticleRequest("Title", "Text", "Author", null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteRemovesArticleAndItsRanking() {
        Article article = article(1L, "Title");
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));

        articleService.delete(1L);

        verify(articleRepository).delete(article);
        verify(popularContentService).removeFromRanking(ContentType.ARTICLE, 1L);
    }

    @Test
    void deleteThrowsWhenArticleIsMissing() {
        when(articleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(articleRepository, never()).delete(any());
        verifyNoInteractions(popularContentService);
    }

    private static Article article(Long id, String title) {
        Article article = new Article(title, "Text", "Author", PUBLISHED_AT);
        ReflectionTestUtils.setField(article, "id", id);
        return article;
    }
}
