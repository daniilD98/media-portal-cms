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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PodcastService {

    private static final String PODCAST = "Podcast";
    private static final String EPISODE = "Episode";

    private final PodcastRepository podcastRepository;

    public PodcastService(PodcastRepository podcastRepository) {
        this.podcastRepository = podcastRepository;
    }

    public List<PodcastResponse> findAll() {
        return podcastRepository.findAll().stream().map(PodcastResponse::from).toList();
    }

    public PodcastResponse findById(Long id) {
        return PodcastResponse.from(getPodcastOrThrow(id));
    }

    @Transactional
    public PodcastResponse create(PodcastRequest request) {
        return PodcastResponse.from(podcastRepository.save(new Podcast(request.title())));
    }

    @Transactional
    public PodcastResponse update(Long id, PodcastRequest request) {
        Podcast podcast = getPodcastOrThrow(id);
        podcast.setTitle(request.title());
        return PodcastResponse.from(podcast);
    }

    @Transactional
    public void delete(Long id) {
        podcastRepository.delete(getPodcastOrThrow(id));
    }

    public List<EpisodeResponse> findEpisodes(Long podcastId) {
        return getPodcastOrThrow(podcastId).getEpisodes().stream().map(EpisodeResponse::from).toList();
    }

    public EpisodeResponse findEpisode(Long podcastId, Long episodeId) {
        Podcast podcast = getPodcastOrThrow(podcastId);
        return EpisodeResponse.from(getEpisodeOrThrow(podcast, episodeId));
    }

    @Transactional
    public EpisodeResponse addEpisode(Long podcastId, EpisodeRequest request) {
        Podcast podcast = getPodcastOrThrow(podcastId);
        ensureNumberIsFree(podcast, request.number(), null);

        PodcastEpisode episode = new PodcastEpisode(request.number(), request.title(),
                request.audioUrl(), request.durationSeconds());
        podcast.addEpisode(episode);
        podcastRepository.flush();
        return EpisodeResponse.from(episode);
    }

    @Transactional
    public EpisodeResponse updateEpisode(Long podcastId, Long episodeId, EpisodeRequest request) {
        Podcast podcast = getPodcastOrThrow(podcastId);
        PodcastEpisode episode = getEpisodeOrThrow(podcast, episodeId);
        ensureNumberIsFree(podcast, request.number(), episodeId);

        episode.setNumber(request.number());
        episode.setTitle(request.title());
        episode.setAudioUrl(request.audioUrl());
        episode.setDurationSeconds(request.durationSeconds());
        return EpisodeResponse.from(episode);
    }

    @Transactional
    public void deleteEpisode(Long podcastId, Long episodeId) {
        Podcast podcast = getPodcastOrThrow(podcastId);
        podcast.removeEpisode(getEpisodeOrThrow(podcast, episodeId));
    }

    private Podcast getPodcastOrThrow(Long id) {
        return podcastRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(PODCAST, id));
    }

    private PodcastEpisode getEpisodeOrThrow(Podcast podcast, Long episodeId) {
        return podcast.getEpisodes().stream()
                .filter(e -> e.getId().equals(episodeId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(EPISODE, episodeId));
    }

    private void ensureNumberIsFree(Podcast podcast, int number, Long excludedEpisodeId) {
        boolean taken = podcast.getEpisodes().stream()
                .anyMatch(e -> e.getNumber() == number && !e.getId().equals(excludedEpisodeId));
        if (taken) {
            throw new ConflictException(
                    "Episode with number " + number + " already exists in podcast " + podcast.getId());
        }
    }
}
