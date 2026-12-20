package com.example.mediaportal.statistics;

import com.example.mediaportal.config.PopularContentProperties;
import com.example.mediaportal.entity.Article;
import com.example.mediaportal.entity.Podcast;
import com.example.mediaportal.entity.Video;
import com.example.mediaportal.repository.ArticleRepository;
import com.example.mediaportal.repository.PodcastRepository;
import com.example.mediaportal.repository.VideoRepository;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations.TypedTuple;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

@Service
public class PopularContentService {

    static final String BUCKET_PREFIX = "views:minute:";
    static final String TOP_PREFIX = "views:top:";
    private static final Duration TOP_KEY_TTL = Duration.ofMinutes(1);

    private final StringRedisTemplate redisTemplate;
    private final Clock clock;
    private final PopularContentProperties properties;
    private final ArticleRepository articleRepository;
    private final VideoRepository videoRepository;
    private final PodcastRepository podcastRepository;

    public PopularContentService(StringRedisTemplate redisTemplate,
                                 Clock clock,
                                 PopularContentProperties properties,
                                 ArticleRepository articleRepository,
                                 VideoRepository videoRepository,
                                 PodcastRepository podcastRepository) {
        this.redisTemplate = redisTemplate;
        this.clock = clock;
        this.properties = properties;
        this.articleRepository = articleRepository;
        this.videoRepository = videoRepository;
        this.podcastRepository = podcastRepository;
    }

    public void recordView(ContentType type, Long id) {
        String bucket = bucketKey(currentMinute());
        redisTemplate.opsForZSet().incrementScore(bucket, member(type, id), 1);
        redisTemplate.expire(bucket, properties.window().plusMinutes(1));
    }

    public void removeFromRanking(ContentType type, Long id) {
        String member = member(type, id);
        windowKeys(currentMinute()).forEach(key -> redisTemplate.opsForZSet().remove(key, member));
    }

    @Transactional(readOnly = true)
    public List<PopularContentResponse> getTop() {
        long now = currentMinute();
        List<String> keys = windowKeys(now);
        String topKey = TOP_PREFIX + now;

        redisTemplate.opsForZSet().unionAndStore(keys.get(0), keys.subList(1, keys.size()), topKey);
        redisTemplate.expire(topKey, TOP_KEY_TTL);

        Set<TypedTuple<String>> ranked = redisTemplate.opsForZSet()
                .reverseRangeWithScores(topKey, 0, properties.limit() - 1L);
        if (ranked == null || ranked.isEmpty()) {
            return List.of();
        }

        List<RankedItem> items = ranked.stream()
                .map(tuple -> RankedItem.parse(tuple.getValue(), tuple.getScore()))
                .toList();
        Map<ContentType, Map<Long, String>> titles = loadTitles(items);

        List<PopularContentResponse> result = new ArrayList<>();
        for (RankedItem item : items) {
            String title = titles.get(item.type()).get(item.id());
            if (title != null) {
                result.add(new PopularContentResponse(item.type(), item.id(), title, item.views()));
            }
        }
        return result;
    }

    private Map<ContentType, Map<Long, String>> loadTitles(List<RankedItem> items) {
        Map<ContentType, Set<Long>> idsByType = new EnumMap<>(ContentType.class);
        for (ContentType type : ContentType.values()) {
            idsByType.put(type, new HashSet<>());
        }
        items.forEach(item -> idsByType.get(item.type()).add(item.id()));

        Map<ContentType, Map<Long, String>> titles = new EnumMap<>(ContentType.class);
        titles.put(ContentType.ARTICLE, toTitleMap(
                articleRepository.findAllById(idsByType.get(ContentType.ARTICLE)), Article::getId, Article::getTitle));
        titles.put(ContentType.VIDEO, toTitleMap(
                videoRepository.findAllById(idsByType.get(ContentType.VIDEO)), Video::getId, Video::getTitle));
        titles.put(ContentType.PODCAST, toTitleMap(
                podcastRepository.findAllById(idsByType.get(ContentType.PODCAST)), Podcast::getId, Podcast::getTitle));
        return titles;
    }

    private static <T> Map<Long, String> toTitleMap(Collection<T> entities,
                                                    Function<T, Long> idGetter,
                                                    Function<T, String> titleGetter) {
        return entities.stream().collect(Collectors.toMap(idGetter, titleGetter));
    }

    private List<String> windowKeys(long nowMinute) {
        long minutes = Math.max(1, properties.window().toMinutes());
        return LongStream.range(0, minutes)
                .mapToObj(offset -> bucketKey(nowMinute - offset))
                .toList();
    }

    private long currentMinute() {
        return clock.millis() / Duration.ofMinutes(1).toMillis();
    }

    static String bucketKey(long minute) {
        return BUCKET_PREFIX + minute;
    }

    static String member(ContentType type, Long id) {
        return type.key() + ":" + id;
    }

    private record RankedItem(ContentType type, Long id, long views) {

        static RankedItem parse(String member, Double score) {
            int separator = member.indexOf(':');
            ContentType type = ContentType.fromKey(member.substring(0, separator));
            Long id = Long.valueOf(member.substring(separator + 1));
            return new RankedItem(type, id, score == null ? 0 : score.longValue());
        }
    }
}
