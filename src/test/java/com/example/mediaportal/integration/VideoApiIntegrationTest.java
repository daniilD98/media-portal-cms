package com.example.mediaportal.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VideoApiIntegrationTest extends AbstractIntegrationTest {

    @Test
    void fullCrudLifecycle() throws Exception {
        long id = create("/api/videos", videoJson("Legions of Rome", 600));

        mockMvc.perform(get("/api/videos/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Legions of Rome"))
                .andExpect(jsonPath("$.url").value("https://video.example.com/watch"))
                .andExpect(jsonPath("$.durationSeconds").value(600));

        mockMvc.perform(get("/api/videos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(put("/api/videos/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(videoJson("Legions of Rome, part 2", 900)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationSeconds").value(900));

        mockMvc.perform(delete("/api/videos/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/videos/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Video with id " + id + " not found"));
    }

    @Test
    void nonPositiveDurationReturns400() throws Exception {
        mockMvc.perform(post("/api/videos").contentType(MediaType.APPLICATION_JSON)
                        .content(videoJson("Broken", -5)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations[0].field").value("durationSeconds"));
    }

    @Test
    void missingRequiredFieldsReturn400() throws Exception {
        mockMvc.perform(post("/api/videos").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.violations", hasSize(3)));
    }
}
