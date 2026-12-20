package com.example.mediaportal.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ArticleApiIntegrationTest extends AbstractIntegrationTest {

    @Test
    void createReturns201WithLocationAndBody() throws Exception {
        mockMvc.perform(post("/api/articles").contentType(MediaType.APPLICATION_JSON).content(articleJson("Rise of Rome")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/articles/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Rise of Rome"))
                .andExpect(jsonPath("$.author").value("Daniil"))
                .andExpect(jsonPath("$.publishedAt").value("2026-12-01T10:00:00Z"));
    }

    @Test
    void createWithoutPublicationDateUsesCurrentTime() throws Exception {
        mockMvc.perform(post("/api/articles").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Draft","text":"Text","author":"Daniil"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.publishedAt").isNotEmpty());
    }

    @Test
    void getByIdAndListReturnStoredArticles() throws Exception {
        long id = create("/api/articles", articleJson("Rise of Rome"));
        create("/api/articles", articleJson("Fall of Rome"));

        mockMvc.perform(get("/api/articles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("Rise of Rome"));

        mockMvc.perform(get("/api/articles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].title", containsInAnyOrder("Rise of Rome", "Fall of Rome")));
    }

    @Test
    void updateChangesArticle() throws Exception {
        long id = create("/api/articles", articleJson("Old title"));

        mockMvc.perform(put("/api/articles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content(articleJson("New title")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New title"));

        mockMvc.perform(get("/api/articles/{id}", id))
                .andExpect(jsonPath("$.title").value("New title"));
    }

    @Test
    void deleteReturns204AndArticleDisappears() throws Exception {
        long id = create("/api/articles", articleJson("To delete"));

        mockMvc.perform(delete("/api/articles/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/articles/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingArticleReturns404InUnifiedFormat() throws Exception {
        mockMvc.perform(get("/api/articles/{id}", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Article with id 999 not found"))
                .andExpect(jsonPath("$.path").value("/api/articles/999"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void updateAndDeleteOfMissingArticleReturn404() throws Exception {
        mockMvc.perform(put("/api/articles/{id}", 999).contentType(MediaType.APPLICATION_JSON)
                        .content(articleJson("Title")))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/articles/{id}", 999))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidArticleReturns400WithFieldViolations() throws Exception {
        mockMvc.perform(post("/api/articles").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"","text":"Text"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.violations[*].field", containsInAnyOrder("title", "author")));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/articles").contentType(MediaType.APPLICATION_JSON).content("{bad json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/articles"));
    }

    @Test
    void nonNumericIdReturns400() throws Exception {
        mockMvc.perform(get("/api/articles/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
