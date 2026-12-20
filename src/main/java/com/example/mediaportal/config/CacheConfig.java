package com.example.mediaportal.config;

import com.example.mediaportal.dto.ArticleResponse;
import com.example.mediaportal.dto.PodcastResponse;
import com.example.mediaportal.dto.VideoResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

@Configuration
public class CacheConfig {

    public static final String ARTICLES = "articles";
    public static final String VIDEOS = "videos";
    public static final String PODCASTS = "podcasts";

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory,
                                          ObjectMapper objectMapper,
                                          ContentCacheProperties properties) {
        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(baseConfig(properties))
                .withCacheConfiguration(ARTICLES, typedConfig(properties, objectMapper, ArticleResponse.class))
                .withCacheConfiguration(VIDEOS, typedConfig(properties, objectMapper, VideoResponse.class))
                .withCacheConfiguration(PODCASTS, typedConfig(properties, objectMapper, PodcastResponse.class))
                .build();
    }

    private static RedisCacheConfiguration baseConfig(ContentCacheProperties properties) {
        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(properties.ttl())
                .disableCachingNullValues();
    }

    private static <T> RedisCacheConfiguration typedConfig(ContentCacheProperties properties,
                                                           ObjectMapper objectMapper,
                                                           Class<T> type) {
        Jackson2JsonRedisSerializer<T> serializer = new Jackson2JsonRedisSerializer<>(objectMapper, type);
        return baseConfig(properties)
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
    }
}
