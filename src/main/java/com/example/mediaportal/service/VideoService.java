package com.example.mediaportal.service;

import com.example.mediaportal.dto.VideoRequest;
import com.example.mediaportal.dto.VideoResponse;
import com.example.mediaportal.entity.Video;
import com.example.mediaportal.exception.ResourceNotFoundException;
import com.example.mediaportal.repository.VideoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class VideoService {

    private static final String RESOURCE = "Video";

    private final VideoRepository videoRepository;

    public VideoService(VideoRepository videoRepository) {
        this.videoRepository = videoRepository;
    }

    public List<VideoResponse> findAll() {
        return videoRepository.findAll().stream().map(VideoResponse::from).toList();
    }

    public VideoResponse findById(Long id) {
        return VideoResponse.from(getOrThrow(id));
    }

    @Transactional
    public VideoResponse create(VideoRequest request) {
        Video video = new Video(request.title(), request.url(), request.durationSeconds());
        return VideoResponse.from(videoRepository.save(video));
    }

    @Transactional
    public VideoResponse update(Long id, VideoRequest request) {
        Video video = getOrThrow(id);
        video.setTitle(request.title());
        video.setUrl(request.url());
        video.setDurationSeconds(request.durationSeconds());
        return VideoResponse.from(video);
    }

    @Transactional
    public void delete(Long id) {
        videoRepository.delete(getOrThrow(id));
    }

    private Video getOrThrow(Long id) {
        return videoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }
}
