package com.example.mediaportal.dto;

import com.example.mediaportal.entity.Podcast;

import java.util.List;

public record PodcastResponse(Long id, String title, List<EpisodeResponse> episodes) {

    public static PodcastResponse from(Podcast podcast) {
        return new PodcastResponse(podcast.getId(), podcast.getTitle(),
                podcast.getEpisodes().stream().map(EpisodeResponse::from).toList());
    }
}
