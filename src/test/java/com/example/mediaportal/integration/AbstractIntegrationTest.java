package com.example.mediaportal.integration;

import com.example.mediaportal.repository.ArticleRepository;
import com.example.mediaportal.repository.PodcastRepository;
import com.example.mediaportal.repository.VideoRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractIntegrationTest {

    private static final int REDIS_PORT = 6379;

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(REDIS_PORT);

    static {
        POSTGRES.start();
        REDIS.start();
    }

    @DynamicPropertySource
    static void containerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(REDIS_PORT));
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected StringRedisTemplate redisTemplate;

    @Autowired
    protected ArticleRepository articleRepository;

    @Autowired
    protected VideoRepository videoRepository;

    @Autowired
    protected PodcastRepository podcastRepository;

    @BeforeEach
    void resetState() {
        podcastRepository.deleteAll();
        articleRepository.deleteAll();
        videoRepository.deleteAll();
        redisTemplate.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushDb();
            return null;
        });
    }

    protected long create(String url, String json) throws Exception {
        MvcResult result = mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn();
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    protected static String articleJson(String title) {
        return """
                {"title":"%s","text":"Long read about history","author":"Daniil","publishedAt":"2026-12-01T10:00:00Z"}
                """.formatted(title);
    }

    protected static String videoJson(String title, int durationSeconds) {
        return """
                {"title":"%s","url":"https://video.example.com/watch","durationSeconds":%d}
                """.formatted(title, durationSeconds);
    }

    protected static String podcastJson(String title) {
        return """
                {"title":"%s"}
                """.formatted(title);
    }

    protected static String episodeJson(int number, String title) {
        return """
                {"number":%d,"title":"%s","audioUrl":"https://audio.example.com/%d.mp3","durationSeconds":1800}
                """.formatted(number, title, number);
    }
}
