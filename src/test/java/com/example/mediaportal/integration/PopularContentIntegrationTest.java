package com.example.mediaportal.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PopularContentIntegrationTest extends AbstractIntegrationTest {

    @Test
    void mostViewedContentComesFirst() throws Exception {
        long articleId = create("/api/articles", articleJson("Rise of Rome"));
        long videoId = create("/api/videos", videoJson("Legions", 600));
        long podcastId = create("/api/podcasts", podcastJson("History Talks"));

        view("/api/articles/" + articleId, 3);
        view("/api/videos/" + videoId, 1);
        view("/api/podcasts/" + podcastId, 2);

        mockMvc.perform(get("/api/stats/popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].type").value("ARTICLE"))
                .andExpect(jsonPath("$[0].id").value(articleId))
                .andExpect(jsonPath("$[0].title").value("Rise of Rome"))
                .andExpect(jsonPath("$[0].views").value(3))
                .andExpect(jsonPath("$[1].type").value("PODCAST"))
                .andExpect(jsonPath("$[1].views").value(2))
                .andExpect(jsonPath("$[2].type").value("VIDEO"))
                .andExpect(jsonPath("$[2].views").value(1));
    }

    @Test
    void notFoundRequestsAreNotCounted() throws Exception {
        mockMvc.perform(get("/api/articles/{id}", 999)).andExpect(status().isNotFound());

        mockMvc.perform(get("/api/stats/popular"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void deletedContentLeavesRanking() throws Exception {
        long articleId = create("/api/articles", articleJson("Temporary"));
        view("/api/articles/" + articleId, 2);

        mockMvc.perform(delete("/api/articles/{id}", articleId)).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/stats/popular"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void cachedArticleIsServedFromRedisUntilUpdateEvictsIt() throws Exception {
        long id = create("/api/articles", articleJson("Original"));
        String cacheKey = "articles::" + id;

        mockMvc.perform(get("/api/articles/{id}", id)).andExpect(jsonPath("$.title").value("Original"));
        assertThat(redisTemplate.hasKey(cacheKey)).isTrue();

        articleRepository.findById(id).ifPresent(article -> {
            article.setTitle("Changed directly in database");
            articleRepository.save(article);
        });
        mockMvc.perform(get("/api/articles/{id}", id)).andExpect(jsonPath("$.title").value("Original"));

        mockMvc.perform(put("/api/articles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(articleJson("Updated via API")))
                .andExpect(status().isOk());
        assertThat(redisTemplate.hasKey(cacheKey)).isFalse();

        mockMvc.perform(get("/api/articles/{id}", id)).andExpect(jsonPath("$.title").value("Updated via API"));
    }

    @Test
    void deleteEvictsCachedArticle() throws Exception {
        long id = create("/api/articles", articleJson("Cached"));
        mockMvc.perform(get("/api/articles/{id}", id)).andExpect(status().isOk());

        mockMvc.perform(delete("/api/articles/{id}", id)).andExpect(status().isNoContent());

        assertThat(redisTemplate.hasKey("articles::" + id)).isFalse();
        mockMvc.perform(get("/api/articles/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void addingEpisodeEvictsCachedPodcast() throws Exception {
        long podcastId = create("/api/podcasts", podcastJson("History Talks"));
        mockMvc.perform(get("/api/podcasts/{id}", podcastId)).andExpect(jsonPath("$.episodes", hasSize(0)));

        create("/api/podcasts/" + podcastId + "/episodes", episodeJson(1, "New episode"));

        mockMvc.perform(get("/api/podcasts/{id}", podcastId)).andExpect(jsonPath("$.episodes", hasSize(1)));
    }

    private void view(String url, int times) throws Exception {
        for (int i = 0; i < times; i++) {
            mockMvc.perform(get(url)).andExpect(status().isOk());
        }
    }
}
