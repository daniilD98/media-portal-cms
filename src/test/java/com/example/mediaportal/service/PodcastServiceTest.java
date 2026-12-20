package com.example.mediaportal.service;

import com.example.mediaportal.dto.EpisodeRequest;
import com.example.mediaportal.dto.EpisodeResponse;
import com.example.mediaportal.dto.PodcastRequest;
import com.example.mediaportal.dto.PodcastResponse;
import com.example.mediaportal.entity.Podcast;
import com.example.mediaportal.entity.PodcastEpisode;
import com.example.mediaportal.exception.ConflictException;
import com.example.mediaportal.exception.ResourceNotFoundException;
import com.example.mediaportal.repository.PodcastRepository;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PodcastServiceTest {

    @Mock
    private PodcastRepository podcastRepository;

    @Mock
    private PopularContentService popularContentService;

    @InjectMocks
    private PodcastService podcastService;

    @Test
    void findByIdReturnsPodcastWithEpisodes() {
        Podcast podcast = podcast(1L);
        addEpisode(podcast, 10L, 1);
        addEpisode(podcast, 11L, 2);
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));

        PodcastResponse result = podcastService.findById(1L);

        assertThat(result.title()).isEqualTo("History Talks");
        assertThat(result.episodes()).extracting(EpisodeResponse::number).containsExactly(1, 2);
    }

    @Test
    void findByIdThrowsWhenPodcastIsMissing() {
        when(podcastRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> podcastService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Podcast with id 99 not found");
    }

    @Test
    void createSavesPodcastWithoutEpisodes() {
        when(podcastRepository.save(any(Podcast.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PodcastResponse result = podcastService.create(new PodcastRequest("New podcast"));

        assertThat(result.title()).isEqualTo("New podcast");
        assertThat(result.episodes()).isEmpty();
    }

    @Test
    void updateChangesTitle() {
        Podcast podcast = podcast(1L);
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));

        PodcastResponse result = podcastService.update(1L, new PodcastRequest("Renamed"));

        assertThat(result.title()).isEqualTo("Renamed");
        assertThat(podcast.getTitle()).isEqualTo("Renamed");
    }

    @Test
    void deleteRemovesPodcastAndItsRanking() {
        Podcast podcast = podcast(1L);
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));

        podcastService.delete(1L);

        verify(podcastRepository).delete(podcast);
        verify(popularContentService).removeFromRanking(ContentType.PODCAST, 1L);
    }

    @Test
    void addEpisodeAttachesEpisodeToPodcast() {
        Podcast podcast = podcast(1L);
        addEpisode(podcast, 10L, 1);
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));

        EpisodeResponse result = podcastService.addEpisode(1L, episodeRequest(2));

        assertThat(result.number()).isEqualTo(2);
        assertThat(result.title()).isEqualTo("Episode 2");
        assertThat(podcast.getEpisodes()).hasSize(2);
        assertThat(podcast.getEpisodes().get(1).getPodcast()).isSameAs(podcast);
        verify(podcastRepository).flush();
    }

    @Test
    void addEpisodeRejectsDuplicateNumber() {
        Podcast podcast = podcast(1L);
        addEpisode(podcast, 10L, 1);
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));

        assertThatThrownBy(() -> podcastService.addEpisode(1L, episodeRequest(1)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("number 1");
        assertThat(podcast.getEpisodes()).hasSize(1);
        verify(podcastRepository, never()).flush();
    }

    @Test
    void addEpisodeThrowsWhenPodcastIsMissing() {
        when(podcastRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> podcastService.addEpisode(99L, episodeRequest(1)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateEpisodeAllowsKeepingItsOwnNumber() {
        Podcast podcast = podcast(1L);
        PodcastEpisode episode = addEpisode(podcast, 10L, 1);
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));

        EpisodeResponse result = podcastService.updateEpisode(1L, 10L,
                new EpisodeRequest(1, "Updated", "https://audio.example.com/updated.mp3", 900));

        assertThat(result.title()).isEqualTo("Updated");
        assertThat(episode.getDurationSeconds()).isEqualTo(900);
    }

    @Test
    void updateEpisodeRejectsNumberOfAnotherEpisode() {
        Podcast podcast = podcast(1L);
        addEpisode(podcast, 10L, 1);
        addEpisode(podcast, 11L, 2);
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));

        assertThatThrownBy(() -> podcastService.updateEpisode(1L, 11L, episodeRequest(1)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void updateEpisodeThrowsWhenEpisodeIsMissing() {
        Podcast podcast = podcast(1L);
        addEpisode(podcast, 10L, 1);
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));

        assertThatThrownBy(() -> podcastService.updateEpisode(1L, 99L, episodeRequest(5)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Episode with id 99 not found");
    }

    @Test
    void deleteEpisodeRemovesEpisodeFromPodcast() {
        Podcast podcast = podcast(1L);
        addEpisode(podcast, 10L, 1);
        PodcastEpisode second = addEpisode(podcast, 11L, 2);
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast));

        podcastService.deleteEpisode(1L, 10L);

        assertThat(podcast.getEpisodes()).containsExactly(second);
    }

    private static Podcast podcast(Long id) {
        Podcast podcast = new Podcast("History Talks");
        ReflectionTestUtils.setField(podcast, "id", id);
        return podcast;
    }

    private static PodcastEpisode addEpisode(Podcast podcast, Long id, int number) {
        PodcastEpisode episode = new PodcastEpisode(number, "Episode " + number,
                "https://audio.example.com/" + number + ".mp3", 600);
        ReflectionTestUtils.setField(episode, "id", id);
        podcast.addEpisode(episode);
        return episode;
    }

    private static EpisodeRequest episodeRequest(int number) {
        return new EpisodeRequest(number, "Episode " + number, "https://audio.example.com/" + number + ".mp3", 600);
    }
}
