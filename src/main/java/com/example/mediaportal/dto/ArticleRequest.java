package com.example.mediaportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record ArticleRequest(
        @NotBlank(message = "title must not be blank")
        @Size(max = 255, message = "title must be at most 255 characters")
        String title,

        @NotBlank(message = "text must not be blank")
        String text,

        @NotBlank(message = "author must not be blank")
        @Size(max = 255, message = "author must be at most 255 characters")
        String author,

        Instant publishedAt
) {
}
