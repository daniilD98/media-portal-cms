package com.example.mediaportal.dto;

import com.example.mediaportal.entity.PodcastEpisode;

public record EpisodeResponse(Long id, int number, String title, String audioUrl, int durationSeconds) {

    public static EpisodeResponse from(PodcastEpisode episode) {
        return new EpisodeResponse(episode.getId(), episode.getNumber(), episode.getTitle(),
                episode.getAudioUrl(), episode.getDurationSeconds());
    }
}
