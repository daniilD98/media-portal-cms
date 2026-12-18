package com.example.mediaportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record EpisodeRequest(
        @NotNull(message = "number is required")
        @Positive(message = "number must be positive")
        Integer number,

        @NotBlank(message = "title must not be blank")
        @Size(max = 255, message = "title must be at most 255 characters")
        String title,

        @NotBlank(message = "audioUrl must not be blank")
        @Size(max = 2048, message = "audioUrl must be at most 2048 characters")
        String audioUrl,

        @NotNull(message = "durationSeconds is required")
        @Positive(message = "durationSeconds must be positive")
        Integer durationSeconds
) {
}
