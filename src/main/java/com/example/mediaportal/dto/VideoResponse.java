package com.example.mediaportal.dto;

import com.example.mediaportal.entity.Video;

public record VideoResponse(Long id, String title, String url, int durationSeconds) {

    public static VideoResponse from(Video video) {
        return new VideoResponse(video.getId(), video.getTitle(), video.getUrl(), video.getDurationSeconds());
    }
}
