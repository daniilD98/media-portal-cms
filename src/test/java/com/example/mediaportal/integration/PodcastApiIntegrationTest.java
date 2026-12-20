package com.example.mediaportal.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PodcastApiIntegrationTest extends AbstractIntegrationTest {

    @Test
    void podcastIsReturnedWithItsEpisodes() throws Exception {
        long podcastId = create("/api/podcasts", podcastJson("History Talks"));
        create("/api/podcasts/" + podcastId + "/episodes", episodeJson(1, "Founding of Rome"));
        create("/api/podcasts/" + podcastId + "/episodes", episodeJson(2, "The Republic"));

        mockMvc.perform(get("/api/podcasts/{id}", podcastId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("History Talks"))
                .andExpect(jsonPath("$.episodes", hasSize(2)))
                .andExpect(jsonPath("$.episodes[*].title", containsInAnyOrder("Founding of Rome", "The Republic")));

        mockMvc.perform(get("/api/podcasts/{id}/episodes", podcastId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void updatePodcastTitle() throws Exception {
        long podcastId = create("/api/podcasts", podcastJson("Old"));

        mockMvc.perform(put("/api/podcasts/{id}", podcastId).contentType(MediaType.APPLICATION_JSON)
                        .content(podcastJson("New")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New"));
    }

    @Test
    void episodeCanBeReadUpdatedAndDeleted() throws Exception {
        long podcastId = create("/api/podcasts", podcastJson("History Talks"));
        long episodeId = create("/api/podcasts/" + podcastId + "/episodes", episodeJson(1, "Draft"));

        mockMvc.perform(get("/api/podcasts/{p}/episodes/{e}", podcastId, episodeId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.audioUrl").value("https://audio.example.com/1.mp3"));

        mockMvc.perform(put("/api/podcasts/{p}/episodes/{e}", podcastId, episodeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(episodeJson(1, "Final")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Final"));

        mockMvc.perform(get("/api/podcasts/{id}", podcastId))
                .andExpect(jsonPath("$.episodes[0].title").value("Final"));

        mockMvc.perform(delete("/api/podcasts/{p}/episodes/{e}", podcastId, episodeId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/podcasts/{p}/episodes/{e}", podcastId, episodeId))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/podcasts/{id}", podcastId))
                .andExpect(jsonPath("$.episodes", hasSize(0)));
    }

    @Test
    void duplicateEpisodeNumberReturns409() throws Exception {
        long podcastId = create("/api/podcasts", podcastJson("History Talks"));
        create("/api/podcasts/" + podcastId + "/episodes", episodeJson(1, "First"));

        mockMvc.perform(post("/api/podcasts/{id}/episodes", podcastId).contentType(MediaType.APPLICATION_JSON)
                        .content(episodeJson(1, "Duplicate")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void episodeOfMissingPodcastReturns404() throws Exception {
        mockMvc.perform(post("/api/podcasts/{id}/episodes", 999).contentType(MediaType.APPLICATION_JSON)
                        .content(episodeJson(1, "Orphan")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Podcast with id 999 not found"));
    }

    @Test
    void invalidEpisodeReturns400() throws Exception {
        long podcastId = create("/api/podcasts", podcastJson("History Talks"));

        mockMvc.perform(post("/api/podcasts/{id}/episodes", podcastId).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"number":0,"title":"","audioUrl":"","durationSeconds":10}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[*].field", containsInAnyOrder("number", "title", "audioUrl")));
    }

    @Test
    void deletingPodcastDeletesItsEpisodes() throws Exception {
        long podcastId = create("/api/podcasts", podcastJson("History Talks"));
        create("/api/podcasts/" + podcastId + "/episodes", episodeJson(1, "First"));

        mockMvc.perform(delete("/api/podcasts/{id}", podcastId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/podcasts/{id}/episodes", podcastId))
                .andExpect(status().isNotFound());
    }
}
