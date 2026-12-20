package com.example.mediaportal.service;

import com.example.mediaportal.dto.VideoRequest;
import com.example.mediaportal.dto.VideoResponse;
import com.example.mediaportal.entity.Video;
import com.example.mediaportal.exception.ResourceNotFoundException;
import com.example.mediaportal.repository.VideoRepository;
import com.example.mediaportal.statistics.ContentType;
import com.example.mediaportal.statistics.PopularContentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VideoServiceTest {

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private PopularContentService popularContentService;

    @InjectMocks
    private VideoService videoService;

    @Test
    void findByIdReturnsVideo() {
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video(1L, "Carthage")));

        VideoResponse result = videoService.findById(1L);

        assertThat(result).isEqualTo(new VideoResponse(1L, "Carthage", "https://video.example.com/1", 600));
    }

    @Test
    void findByIdThrowsWhenVideoIsMissing() {
        when(videoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> videoService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Video with id 99 not found");
    }

    @Test
    void createSavesVideo() {
        when(videoRepository.save(any(Video.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VideoResponse result = videoService.create(new VideoRequest("Title", "https://video.example.com/2", 120));

        assertThat(result.title()).isEqualTo("Title");
        assertThat(result.url()).isEqualTo("https://video.example.com/2");
        assertThat(result.durationSeconds()).isEqualTo(120);
    }

    @Test
    void updateChangesAllFields() {
        Video video = video(1L, "Old");
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video));

        VideoResponse result = videoService.update(1L, new VideoRequest("New", "https://video.example.com/new", 30));

        assertThat(result).isEqualTo(new VideoResponse(1L, "New", "https://video.example.com/new", 30));
        assertThat(video.getDurationSeconds()).isEqualTo(30);
    }

    @Test
    void updateThrowsWhenVideoIsMissing() {
        when(videoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> videoService.update(99L, new VideoRequest("Title", "https://x", 10)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteRemovesVideoAndItsRanking() {
        Video video = video(1L, "Title");
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video));

        videoService.delete(1L);

        verify(videoRepository).delete(video);
        verify(popularContentService).removeFromRanking(ContentType.VIDEO, 1L);
    }

    @Test
    void deleteThrowsWhenVideoIsMissing() {
        when(videoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> videoService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(videoRepository, never()).delete(any());
        verifyNoInteractions(popularContentService);
    }

    private static Video video(Long id, String title) {
        Video video = new Video(title, "https://video.example.com/" + id, 600);
        ReflectionTestUtils.setField(video, "id", id);
        return video;
    }
}
