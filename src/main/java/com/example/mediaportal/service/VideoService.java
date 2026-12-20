package com.example.mediaportal.service;

import com.example.mediaportal.config.CacheConfig;
import com.example.mediaportal.dto.VideoRequest;
import com.example.mediaportal.dto.VideoResponse;
import com.example.mediaportal.entity.Video;
import com.example.mediaportal.exception.ResourceNotFoundException;
import com.example.mediaportal.repository.VideoRepository;
import com.example.mediaportal.statistics.ContentType;
import com.example.mediaportal.statistics.PopularContentService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class VideoService {

    private static final String RESOURCE = "Video";

    private final VideoRepository videoRepository;
    private final PopularContentService popularContentService;

    public VideoService(VideoRepository videoRepository, PopularContentService popularContentService) {
        this.videoRepository = videoRepository;
        this.popularContentService = popularContentService;
    }

    public List<VideoResponse> findAll() {
        return videoRepository.findAll().stream().map(VideoResponse::from).toList();
    }

    @Cacheable(cacheNames = CacheConfig.VIDEOS, key = "#id")
    public VideoResponse findById(Long id) {
        return VideoResponse.from(getOrThrow(id));
    }

    @Transactional
    public VideoResponse create(VideoRequest request) {
        Video video = new Video(request.title(), request.url(), request.durationSeconds());
        return VideoResponse.from(videoRepository.save(video));
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.VIDEOS, key = "#id")
    public VideoResponse update(Long id, VideoRequest request) {
        Video video = getOrThrow(id);
        video.setTitle(request.title());
        video.setUrl(request.url());
        video.setDurationSeconds(request.durationSeconds());
        return VideoResponse.from(video);
    }

    @Transactional
    @CacheEvict(cacheNames = CacheConfig.VIDEOS, key = "#id")
    public void delete(Long id) {
        videoRepository.delete(getOrThrow(id));
        popularContentService.removeFromRanking(ContentType.VIDEO, id);
    }

    private Video getOrThrow(Long id) {
        return videoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE, id));
    }
}
