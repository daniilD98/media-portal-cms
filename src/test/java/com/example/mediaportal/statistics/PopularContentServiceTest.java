package com.example.mediaportal.statistics;

import com.example.mediaportal.config.PopularContentProperties;
import com.example.mediaportal.entity.Article;
import com.example.mediaportal.entity.Video;
import com.example.mediaportal.repository.ArticleRepository;
import com.example.mediaportal.repository.PodcastRepository;
import com.example.mediaportal.repository.VideoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.DefaultTypedTuple;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PopularContentServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-20T12:30:45Z");
    private static final long NOW_MINUTE = NOW.toEpochMilli() / 60_000;
    private static final String TOP_KEY = "views:top:" + NOW_MINUTE;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ZSetOperations<String, String> zSetOperations;

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private PodcastRepository podcastRepository;

    @Captor
    private ArgumentCaptor<Collection<String>> otherKeysCaptor;

    private PopularContentService service;

    @BeforeEach
    void setUp() {
        lenient().when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        service = new PopularContentService(
                redisTemplate,
                Clock.fixed(NOW, ZoneOffset.UTC),
                new PopularContentProperties(Duration.ofMinutes(60), 10),
                articleRepository,
                videoRepository,
                podcastRepository);
    }

    @Test
    void recordViewIncrementsScoreInCurrentMinuteBucket() {
        service.recordView(ContentType.ARTICLE, 5L);

        verify(zSetOperations).incrementScore(bucket(NOW_MINUTE), "article:5", 1);
        verify(redisTemplate).expire(bucket(NOW_MINUTE), Duration.ofMinutes(61));
    }

    @Test
    void removeFromRankingCleansWholeWindow() {
        service.removeFromRanking(ContentType.VIDEO, 7L);

        verify(zSetOperations, times(60)).remove(anyString(), eq("video:7"));
        verify(zSetOperations).remove(bucket(NOW_MINUTE), "video:7");
        verify(zSetOperations).remove(bucket(NOW_MINUTE - 59), "video:7");
    }

    @Test
    void getTopUnionsLastHourAndResolvesTitles() {
        Set<TypedTuple<String>> ranked = new LinkedHashSet<>();
        ranked.add(new DefaultTypedTuple<>("video:2", 5.0));
        ranked.add(new DefaultTypedTuple<>("article:1", 3.0));
        ranked.add(new DefaultTypedTuple<>("article:9", 2.0));
        when(zSetOperations.reverseRangeWithScores(TOP_KEY, 0, 9)).thenReturn(ranked);
        when(articleRepository.findAllById(any())).thenReturn(List.of(article(1L, "Rise of Rome")));
        when(videoRepository.findAllById(any())).thenReturn(List.of(video(2L, "Fall of Carthage")));
        when(podcastRepository.findAllById(any())).thenReturn(List.of());

        List<PopularContentResponse> top = service.getTop();

        assertThat(top).containsExactly(
                new PopularContentResponse(ContentType.VIDEO, 2L, "Fall of Carthage", 5),
                new PopularContentResponse(ContentType.ARTICLE, 1L, "Rise of Rome", 3));
        verify(zSetOperations).unionAndStore(eq(bucket(NOW_MINUTE)), otherKeysCaptor.capture(), eq(TOP_KEY));
        assertThat(otherKeysCaptor.getValue())
                .hasSize(59)
                .contains(bucket(NOW_MINUTE - 1), bucket(NOW_MINUTE - 59))
                .doesNotContain(bucket(NOW_MINUTE), bucket(NOW_MINUTE - 60));
    }

    @Test
    void getTopReturnsEmptyListWhenThereAreNoViews() {
        when(zSetOperations.reverseRangeWithScores(TOP_KEY, 0, 9)).thenReturn(Set.of());

        assertThat(service.getTop()).isEmpty();
        verifyNoInteractions(articleRepository, videoRepository, podcastRepository);
    }

    private static String bucket(long minute) {
        return "views:minute:" + minute;
    }

    private static Article article(Long id, String title) {
        Article article = new Article(title, "Text", "Author", NOW);
        ReflectionTestUtils.setField(article, "id", id);
        return article;
    }

    private static Video video(Long id, String title) {
        Video video = new Video(title, "https://video.example.com/" + id, 300);
        ReflectionTestUtils.setField(video, "id", id);
        return video;
    }
}
